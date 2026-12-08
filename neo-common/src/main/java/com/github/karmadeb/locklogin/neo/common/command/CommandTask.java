package com.github.karmadeb.locklogin.neo.common.command;

import java.util.concurrent.ScheduledFuture;

public record CommandTask(String command, ScheduledFuture<?> task, ScheduledFuture<?> timeout) {
}