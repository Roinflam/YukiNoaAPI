package pers.tany.yukinoaapi.interfacepart.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

// 编译目标是 1.17.1 API + Java 8，Folia 的调度接口只能反射调
final class FoliaBridge {

    static final boolean FOLIA;

    private static Method getGlobal, getRegion, getAsync, getEntityScheduler;
    private static Method globalRun, globalDelayed, globalTimer, globalCancel;
    private static Method regionRun, regionDelayed, regionTimer;
    private static Method entityRun, entityDelayed, entityTimer;
    private static Method asyncNow, asyncDelayed, asyncTimer, asyncCancel;
    private static Method taskCancel, teleportAsync, ownsEntity, ownsLocation;

    static {
        boolean folia;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            folia = true;
        } catch (ClassNotFoundException e) {
            folia = false;
        }
        if (folia) {
            try {
                String pkg = "io.papermc.paper.threadedregions.scheduler.";
                Class<?> grs = Class.forName(pkg + "GlobalRegionScheduler");
                Class<?> rs = Class.forName(pkg + "RegionScheduler");
                Class<?> es = Class.forName(pkg + "EntityScheduler");
                Class<?> as = Class.forName(pkg + "AsyncScheduler");
                Class<?> st = Class.forName(pkg + "ScheduledTask");
                getGlobal = Server.class.getMethod("getGlobalRegionScheduler");
                getRegion = Server.class.getMethod("getRegionScheduler");
                getAsync = Server.class.getMethod("getAsyncScheduler");
                getEntityScheduler = Entity.class.getMethod("getScheduler");
                globalRun = grs.getMethod("run", Plugin.class, Consumer.class);
                globalDelayed = grs.getMethod("runDelayed", Plugin.class, Consumer.class, long.class);
                globalTimer = grs.getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class);
                globalCancel = grs.getMethod("cancelTasks", Plugin.class);
                regionRun = rs.getMethod("run", Plugin.class, Location.class, Consumer.class);
                regionDelayed = rs.getMethod("runDelayed", Plugin.class, Location.class, Consumer.class, long.class);
                regionTimer = rs.getMethod("runAtFixedRate", Plugin.class, Location.class, Consumer.class, long.class, long.class);
                entityRun = es.getMethod("run", Plugin.class, Consumer.class, Runnable.class);
                entityDelayed = es.getMethod("runDelayed", Plugin.class, Consumer.class, Runnable.class, long.class);
                entityTimer = es.getMethod("runAtFixedRate", Plugin.class, Consumer.class, Runnable.class, long.class, long.class);
                asyncNow = as.getMethod("runNow", Plugin.class, Consumer.class);
                asyncDelayed = as.getMethod("runDelayed", Plugin.class, Consumer.class, long.class, TimeUnit.class);
                asyncTimer = as.getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class, TimeUnit.class);
                asyncCancel = as.getMethod("cancelTasks", Plugin.class);
                taskCancel = st.getMethod("cancel");
                teleportAsync = Entity.class.getMethod("teleportAsync", Location.class, PlayerTeleportEvent.TeleportCause.class);
                ownsEntity = Server.class.getMethod("isOwnedByCurrentRegion", Entity.class);
                ownsLocation = Server.class.getMethod("isOwnedByCurrentRegion", Location.class);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Folia scheduler API not found", e);
            }
        }
        FOLIA = folia;
    }

    private FoliaBridge() {
    }

    static Consumer<IScheduler.Task> wrap(Runnable task) {
        return t -> task.run();
    }

    static IScheduler.Task global(Plugin plugin, Consumer<IScheduler.Task> task, long delay, long period) {
        if (!FOLIA) {
            return bukkit(plugin, task, delay, period, false);
        }
        FoliaTask handle = new FoliaTask();
        Object scheduler = call(getGlobal, Bukkit.getServer());
        Consumer<Object> body = handle.body(task);
        if (period > 0) {
            handle.set(call(globalTimer, scheduler, plugin, body, Math.max(1, delay), period));
        } else if (delay <= 0) {
            handle.set(call(globalRun, scheduler, plugin, body));
        } else {
            handle.set(call(globalDelayed, scheduler, plugin, body, delay));
        }
        return handle;
    }

    static IScheduler.Task region(Plugin plugin, Location location, Consumer<IScheduler.Task> task, long delay, long period) {
        if (!FOLIA) {
            return bukkit(plugin, task, delay, period, false);
        }
        FoliaTask handle = new FoliaTask();
        Object scheduler = call(getRegion, Bukkit.getServer());
        Consumer<Object> body = handle.body(task);
        if (period > 0) {
            handle.set(call(regionTimer, scheduler, plugin, location, body, Math.max(1, delay), period));
        } else if (delay <= 0) {
            handle.set(call(regionRun, scheduler, plugin, location, body));
        } else {
            handle.set(call(regionDelayed, scheduler, plugin, location, body, delay));
        }
        return handle;
    }

    static IScheduler.Task entity(Plugin plugin, Entity entity, Consumer<IScheduler.Task> task, Runnable retired, long delay, long period) {
        if (!FOLIA) {
            return bukkit(plugin, task, delay, period, false);
        }
        FoliaTask handle = new FoliaTask();
        Object scheduler = call(getEntityScheduler, entity);
        Consumer<Object> body = handle.body(task);
        Object result;
        if (period > 0) {
            result = call(entityTimer, scheduler, plugin, body, retired, Math.max(1, delay), period);
        } else if (delay <= 0) {
            result = call(entityRun, scheduler, plugin, body, retired);
        } else {
            result = call(entityDelayed, scheduler, plugin, body, retired, delay);
        }
        // 实体已被移除时调度器返回 null，任务不会执行，retired 也不会被调度器调用
        if (result == null) {
            handle.cancelled = true;
            if (retired != null) {
                retired.run();
            }
        } else {
            handle.set(result);
        }
        return handle;
    }

    static IScheduler.Task async(Plugin plugin, Consumer<IScheduler.Task> task, long delay, long period) {
        if (!FOLIA) {
            return bukkit(plugin, task, delay, period, true);
        }
        FoliaTask handle = new FoliaTask();
        Object scheduler = call(getAsync, Bukkit.getServer());
        Consumer<Object> body = handle.body(task);
        if (period > 0) {
            handle.set(call(asyncTimer, scheduler, plugin, body, Math.max(1, delay * 50), period * 50, TimeUnit.MILLISECONDS));
        } else if (delay <= 0) {
            handle.set(call(asyncNow, scheduler, plugin, body));
        } else {
            handle.set(call(asyncDelayed, scheduler, plugin, body, delay * 50, TimeUnit.MILLISECONDS));
        }
        return handle;
    }

    static void cancelAll(Plugin plugin) {
        if (!FOLIA) {
            Bukkit.getScheduler().cancelTasks(plugin);
            return;
        }
        call(globalCancel, call(getGlobal, Bukkit.getServer()), plugin);
        call(asyncCancel, call(getAsync, Bukkit.getServer()), plugin);
    }

    @SuppressWarnings("unchecked")
    static CompletableFuture<Boolean> teleport(Entity entity, Location location, PlayerTeleportEvent.TeleportCause cause) {
        if (!FOLIA) {
            return CompletableFuture.completedFuture(entity.teleport(location, cause));
        }
        return (CompletableFuture<Boolean>) call(teleportAsync, entity, location, cause);
    }

    static boolean owns(Entity entity) {
        if (!FOLIA) {
            return Bukkit.isPrimaryThread();
        }
        return (Boolean) call(ownsEntity, Bukkit.getServer(), entity);
    }

    static boolean owns(Location location) {
        if (!FOLIA) {
            return Bukkit.isPrimaryThread();
        }
        return (Boolean) call(ownsLocation, Bukkit.getServer(), location);
    }

    private static IScheduler.Task bukkit(Plugin plugin, Consumer<IScheduler.Task> task, long delay, long period, boolean async) {
        BukkitTaskHandle handle = new BukkitTaskHandle();
        BukkitRunnable runnable = new BukkitRunnable() {
            @Override
            public void run() {
                if (handle.cancelled) {
                    return;
                }
                task.accept(handle);
            }
        };
        handle.runnable = runnable;
        if (period > 0) {
            if (async) {
                runnable.runTaskTimerAsynchronously(plugin, Math.max(0, delay), period);
            } else {
                runnable.runTaskTimer(plugin, Math.max(0, delay), period);
            }
        } else if (delay <= 0) {
            if (async) {
                runnable.runTaskAsynchronously(plugin);
            } else {
                runnable.runTask(plugin);
            }
        } else {
            if (async) {
                runnable.runTaskLaterAsynchronously(plugin, delay);
            } else {
                runnable.runTaskLater(plugin, delay);
            }
        }
        return handle;
    }

    private static Object call(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new IllegalStateException(cause);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final class BukkitTaskHandle implements IScheduler.Task {
        private volatile boolean cancelled;
        private BukkitRunnable runnable;

        @Override
        public void cancel() {
            cancelled = true;
            try {
                runnable.cancel();
            } catch (IllegalStateException ignored) {
            }
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }

    private static final class FoliaTask implements IScheduler.Task {
        private volatile boolean cancelled;
        private volatile Object task;

        // 回调参数就是 ScheduledTask 本身，先记下来，回调里马上取消也能生效
        Consumer<Object> body(Consumer<IScheduler.Task> task) {
            return scheduled -> {
                this.task = scheduled;
                if (cancelled) {
                    call(taskCancel, scheduled);
                    return;
                }
                task.accept(this);
            };
        }

        void set(Object scheduled) {
            if (scheduled == null) {
                return;
            }
            this.task = scheduled;
            if (cancelled) {
                call(taskCancel, scheduled);
            }
        }

        @Override
        public void cancel() {
            cancelled = true;
            Object scheduled = task;
            if (scheduled != null) {
                call(taskCancel, scheduled);
            }
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }
}
