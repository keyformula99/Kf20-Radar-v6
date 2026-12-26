package com.kf20.radar.command;

import com.kf20.radar.gui.GuiRadarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;

public class CommandBwConfig extends CommandBase {

    @Override
    public String getCommandName() {
        return "bwconfig";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/bwconfig";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true; // client-side command
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        Minecraft.getMinecraft().displayGuiScreen(new GuiRadarConfig());
    }
}
