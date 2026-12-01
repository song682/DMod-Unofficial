package makamys.dmod.content.bundles.bundle.client;

import decok.dfcdvadstf.catframe.model.state.item.EvalContext;
import decok.dfcdvadstf.catframe.model.state.item.EvalResult;
import decok.dfcdvadstf.catframe.model.state.item.ItemStateModel;
import decok.dfcdvadstf.catframe.model.state.item.ItemStateNode;
import makamys.dmod.content.bundles.bundle.BundleContents;
import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * 收纳袋自定义决策树节点注册。
 * <p>
 * 袋内物品层使用通过 {@link ItemStateNode#registerNodeType} 注册的
 * {@code dmod:bundle/selected_item} 决策树节点。该节点是 CatFrame 的
 * {@link ItemStateNode.SpecialNode}：求值时从 {@link EvalContext} 读取当前
 * 收纳袋堆叠，取出选中条目的堆叠并返回 {@link EvalResult#dynamic} 动态层，
 * 由 CatFrame 的 {@link ItemStateModel#render} 递归渲染选中条目自己的模型。
 * 决策树本身由 CatFrame 从 {@code items/} JSON 自动加载。
 * <p>
 * Registers the bundle's custom decision-tree node. CatFrame loads the
 * surrounding decision tree from {@code items/} JSON; this class only supplies
 * the dynamic layer that renders the selected bundled stack.
 */
public final class BundleItemModel {

    /**
     * 决策树节点类型名，供 items/ JSON 引用。
     */
    public static final String BUNDLE_SELECTED_ITEM_NODE = "dmod:bundle/selected_item";

    private BundleItemModel() {}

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
