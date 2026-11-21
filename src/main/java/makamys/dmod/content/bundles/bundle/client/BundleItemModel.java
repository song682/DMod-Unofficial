package makamys.dmod.content.bundles.bundle.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import decok.dfcdvadstf.catframe.model.ModelRegistry;
import decok.dfcdvadstf.catframe.model.state.item.EvalContext;
import decok.dfcdvadstf.catframe.model.state.item.EvalResult;
import decok.dfcdvadstf.catframe.model.state.item.ItemStateModel;
import decok.dfcdvadstf.catframe.model.state.item.ItemStateNode;
import decok.dfcdvadstf.catframe.model.state.item.ItemStateRoot;
import makamys.dmod.content.bundles.bundle.BundleContents;
import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 收纳袋决策树模型 provider。
 * <p>
 * 袋内物品层使用通过 {@link ItemStateNode#registerNodeType} 注册的
 * {@code dmod:bundle_selected_item} 决策树节点。该节点是 CatFrame 的
 * {@link ItemStateNode.SpecialNode}：求值时从 {@link EvalContext} 读取当前
 * 收纳袋堆叠，取出选中条目的堆叠并返回 {@link EvalResult#dynamic} 动态层，
 * 由 {@link ItemStateModel#render} 递归渲染选中条目自己的 CatFrame 模型。
 * <p>
 * 模型注册为 persistent（见 {@link ModelRegistry#registerItemModel}），压制
 * items/ JSON 的自动注册是有意设计：决策树由本类自行 parseRoot 获得，纹理收集
 * 仍由 NamespaceLoadTask 独立完成，两者不冲突。
 * <p>
 * Decision-tree model provider for bundles: the registered
 * {@code dmod:bundle_selected_item} node reads the live bundle stack from the
 * evaluation context and appends the selected stack's own model as a dynamic
 * layer, matching CatFrame's {@code SpecialNode} contract.
 */
public class BundleItemModel extends ItemStateModel {

    /** 决策树节点类型名，供 items/ JSON 引用。 */
    public static final String BUNDLE_SELECTED_ITEM_NODE = "dmod:bundle_selected_item";

    private BundleItemModel(ItemStateNode rootNode) {
        super(rootNode);
    }

    /**
     * Register the bundle's custom items/ decision-tree node with CatFrame 0.10.12+.
     * The node is a {@link ItemStateNode.SpecialNode} that resolves the selected
     * stack from the live bundle stack at evaluation time and returns it as a
     * dynamic layer; no placeholder model path is involved.
     */
    public static void registerNodeTypes() {
        ItemStateNode.registerNodeType(BUNDLE_SELECTED_ITEM_NODE,
                (obj, context) -> new BundleSelectedItemNode());
    }

    /**
     * 从 {@code assets/{namespace}/items/{name}.json} 解析决策树并构造模型。
     */
    public static BundleItemModel load(String namespace, String name) {
        String resource = "/assets/" + namespace + "/items/" + name + ".json";
        try (InputStream stream = BundleItemModel.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("Missing bundle item state JSON: " + resource);
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject json = new JsonParser().parse(reader).getAsJsonObject();
                ItemStateRoot root = ItemStateNode.parseRootFull(json);
                if (root == null || root.model == null) {
                    throw new IllegalStateException("Failed to parse bundle item state: " + resource);
                }
                return new BundleItemModel(root.model);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read bundle item state: " + resource, e);
        }
    }

    /**
     * Special node that appends the bundle's selected stack as a dynamic layer.
     * <p>
     * The bundle contents live in NBT, so they must be resolved per evaluation
     * (per render) rather than at model load time. The returned dynamic layer is
     * handled by {@link ItemStateModel#render} via
     * {@code UniformRenderPipeline.renderItemStack}, which recursively renders the
     * selected item's own registered CatFrame model.
     * <p>
     * Items without an explicitly registered CatFrame model are skipped by
     * {@code renderItemStack} (no vanilla-render fallback), preserving the previous
     * behavior of the hand-written selected-item layer.
     */
    private static final class BundleSelectedItemNode extends ItemStateNode.SpecialNode {

        @Override
        public EvalResult evaluate(Map<String, Comparable<?>> properties, @Nullable EvalContext ctx) {
            if (ctx == null || ctx.getStack() == null) {
                return EvalResult.empty();
            }
            ItemStack selected = BundleContents.getSelectedStack(ctx.getStack());
            if (selected == null || selected.getItem() == null) {
                return EvalResult.empty();
            }
            // Preserve the previous recursion guard: do not render a bundle inside
            // another bundle of the same item variant (previously compared against
            // the same model instance).
            if (selected.getItem() == ctx.getStack().getItem()) {
                return EvalResult.empty();
            }
            return EvalResult.dynamic(selected);
        }
    }
}
