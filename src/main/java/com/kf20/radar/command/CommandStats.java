package com.kf20.radar.command;

import com.kf20.radar.KF20Radar;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.BlockPos;

import java.util.List;

/**
 * /stats         - prints a summary of tracked players (name, FKDR, FK/FD, threat).
 * /stats <name>  - live lookup through the configured API (async, prints when done).
 */
public class CommandStats extends CommandBase {

    @Override
    public String getCommandName() {
        return "stats";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/stats [player]";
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
        if (args.length == 0) {
            KF20Radar.radar.printSummary();
        } else {
            KF20Radar.radar.requestLive(args[0]);
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos) {
        return args.length == 1
                ? getListOfStringsMatchingLastWord(args, KF20Radar.radar.getTrackedNames())
                : null;
    }
}
