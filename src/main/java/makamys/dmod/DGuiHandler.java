package makamys.dmod;

import cpw.mods.fml.common.network.IGuiHandler;
import makamys.dmod.content.village.inventory.gui.GrindStoneScreen;
import makamys.dmod.content.village.inventory.gui.GrindStoneMenu;
import makamys.dmod.content.village.inventory.gui.LoomMenu;
import makamys.dmod.content.village.inventory.gui.LoomScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public class DGuiHandler implements IGuiHandler {

    public static final int GRIDSTONE_GUI_ID = 0;
    public static final int LOOM_GUI_ID = 1;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        switch (id) {
            case GRIDSTONE_GUI_ID:
                return new GrindStoneMenu(player.inventory, world, x, y, z);
            case LOOM_GUI_ID:
                return new LoomMenu(player.inventory, world, x, y, z);
            default:
                return null;
        }
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        switch (id) {
            case GRIDSTONE_GUI_ID:
                return new GrindStoneScreen(new GrindStoneMenu(player.inventory, world, x, y, z));
            case LOOM_GUI_ID:
                return new LoomScreen(new LoomMenu(player.inventory, world, x, y, z));
            default:
                return null;
        }
    }
}
