package pers.tany.yukinoaapi.interfacepart.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;

import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 任务调度，同时兼容 Folia 及其分支（Luminol、Lophine 等）与普通服务端。
 * <p>
 * 普通服务端上所有方法都落到 BukkitScheduler 的同名用法，行为与直接调用一致；
 * Folia 上按任务涉及的对象分别交给全局、区域、实体或异步调度器。
 * 延迟、周期的单位都是 tick，延迟小于 1 时按下一 tick 执行。
 */
public interface IScheduler {

    /**
     * 当前服务端是否为 Folia 或其分支
     *
     * @return 是则 true
     */
    static boolean isFolia() {
        return FoliaBridge.FOLIA;
    }

    /**
     * 下一 tick 在主线程（Folia 上为全局区域线程）执行，适合与具体玩家、坐标无关的逻辑
     *
     * @param plugin 插件
     * @param task   任务
     * @return 任务句柄
     */
    static Task runGlobal(Plugin plugin, Runnable task) {
        return FoliaBridge.global(plugin, FoliaBridge.wrap(task), 0, -1);
    }

    /**
     * 延迟若干 tick 在主线程（Folia 上为全局区域线程）执行
     *
     * @param plugin 插件
     * @param task   任务
     * @param delay  延迟
     * @return 任务句柄
     */
    static Task runGlobalLater(Plugin plugin, Runnable task, long delay) {
        return FoliaBridge.global(plugin, FoliaBridge.wrap(task), delay, -1);
    }

    /**
     * 在主线程（Folia 上为全局区域线程）定时执行，回调参数是本任务的句柄，可在回调里取消
     *
     * @param plugin 插件
     * @param task   任务
     * @param delay  首次延迟
     * @param period 周期
     * @return 任务句柄
     */
    static Task runGlobalTimer(Plugin plugin, Consumer<Task> task, long delay, long period) {
        return FoliaBridge.global(plugin, task, delay, Math.max(1, period));
    }

    /**
     * 下一 tick 在实体所在线程执行；Folia 上实体已被移除时不执行
     *
     * @param plugin 插件
     * @param entity 实体
     * @param task   任务
     * @return 任务句柄
     */
    static Task runAtEntity(Plugin plugin, Entity entity, Runnable task) {
        return FoliaBridge.entity(plugin, entity, FoliaBridge.wrap(task), null, 0, -1);
    }

    /**
     * 延迟若干 tick 在实体所在线程执行
     *
     * @param plugin  插件
     * @param entity  实体
     * @param task    任务
     * @param retired Folia 上实体在执行前被移除（玩家下线等）时改为执行它，可为 null；普通服务端不会调用
     * @param delay   延迟
     * @return 任务句柄
     */
    static Task runAtEntityLater(Plugin plugin, Entity entity, Runnable task, @Nullable Runnable retired, long delay) {
        return FoliaBridge.entity(plugin, entity, FoliaBridge.wrap(task), retired, delay, -1);
    }

    /**
     * 延迟若干 tick 在实体所在线程执行；Folia 上实体在执行前被移除时不执行
     *
     * @param plugin 插件
     * @param entity 实体
     * @param task   任务
     * @param delay  延迟
     * @return 任务句柄
     */
    static Task runAtEntityLater(Plugin plugin, Entity entity, Runnable task, long delay) {
        return FoliaBridge.entity(plugin, entity, FoliaBridge.wrap(task), null, delay, -1);
    }

    /**
     * 在实体所在线程定时执行，回调参数是本任务的句柄
     *
     * @param plugin  插件
     * @param entity  实体
     * @param task    任务
     * @param retired Folia 上实体被移除时执行一次，可为 null
     * @param delay   首次延迟
     * @param period  周期
     * @return 任务句柄
     */
    static Task runAtEntityTimer(Plugin plugin, Entity entity, Consumer<Task> task, @Nullable Runnable retired, long delay, long period) {
        return FoliaBridge.entity(plugin, entity, task, retired, delay, Math.max(1, period));
    }

    /**
     * 在实体所在线程定时执行；Folia 上实体被移除后自动停止
     *
     * @param plugin 插件
     * @param entity 实体
     * @param task   任务
     * @param delay  首次延迟
     * @param period 周期
     * @return 任务句柄
     */
    static Task runAtEntityTimer(Plugin plugin, Entity entity, Consumer<Task> task, long delay, long period) {
        return FoliaBridge.entity(plugin, entity, task, null, delay, Math.max(1, period));
    }

    /**
     * 下一 tick 在坐标所在区域的线程执行（普通服务端为主线程），适合读写某处的方块、在某处生成实体
     *
     * @param plugin   插件
     * @param location 坐标
     * @param task     任务
     * @return 任务句柄
     */
    static Task runAtLocation(Plugin plugin, Location location, Runnable task) {
        return FoliaBridge.region(plugin, location, FoliaBridge.wrap(task), 0, -1);
    }

    /**
     * 延迟若干 tick 在坐标所在区域的线程执行（普通服务端为主线程）
     *
     * @param plugin   插件
     * @param location 坐标
     * @param task     任务
     * @param delay    延迟
     * @return 任务句柄
     */
    static Task runAtLocationLater(Plugin plugin, Location location, Runnable task, long delay) {
        return FoliaBridge.region(plugin, location, FoliaBridge.wrap(task), delay, -1);
    }

    /**
     * 在坐标所在区域的线程定时执行
     *
     * @param plugin   插件
     * @param location 坐标
     * @param task     任务
     * @param delay    首次延迟
     * @param period   周期
     * @return 任务句柄
     */
    static Task runAtLocationTimer(Plugin plugin, Location location, Consumer<Task> task, long delay, long period) {
        return FoliaBridge.region(plugin, location, task, delay, Math.max(1, period));
    }

    /**
     * 立即在异步线程执行
     *
     * @param plugin 插件
     * @param task   任务
     * @return 任务句柄
     */
    static Task runAsync(Plugin plugin, Runnable task) {
        return FoliaBridge.async(plugin, FoliaBridge.wrap(task), 0, -1);
    }

    /**
     * 延迟若干 tick 在异步线程执行
     *
     * @param plugin 插件
     * @param task   任务
     * @param delay  延迟（tick）
     * @return 任务句柄
     */
    static Task runAsyncLater(Plugin plugin, Runnable task, long delay) {
        return FoliaBridge.async(plugin, FoliaBridge.wrap(task), delay, -1);
    }

    /**
     * 在异步线程定时执行
     *
     * @param plugin 插件
     * @param task   任务
     * @param delay  首次延迟（tick）
     * @param period 周期（tick）
     * @return 任务句柄
     */
    static Task runAsyncTimer(Plugin plugin, Consumer<Task> task, long delay, long period) {
        return FoliaBridge.async(plugin, task, delay, Math.max(1, period));
    }

    /**
     * 取消插件的全局任务和异步任务（普通服务端上等同 BukkitScheduler.cancelTasks）。
     * Folia 上实体、区域任务没有统一取消的接口，插件停用时由服务端作废
     *
     * @param plugin 插件
     */
    static void cancelTasks(Plugin plugin) {
        FoliaBridge.cancelAll(plugin);
    }

    /**
     * 传送实体。普通服务端同步传送，返回已完成的结果；Folia 上改用 teleportAsync，传送完成后结果才完成
     *
     * @param entity   实体
     * @param location 目标
     * @param cause    传送原因
     * @return 是否传送成功
     */
    static CompletableFuture<Boolean> teleport(Entity entity, Location location, PlayerTeleportEvent.TeleportCause cause) {
        return FoliaBridge.teleport(entity, location, cause);
    }

    /**
     * 以 PLUGIN 原因传送实体
     *
     * @param entity   实体
     * @param location 目标
     * @return 是否传送成功
     * @see #teleport(Entity, Location, PlayerTeleportEvent.TeleportCause)
     */
    static CompletableFuture<Boolean> teleport(Entity entity, Location location) {
        return FoliaBridge.teleport(entity, location, PlayerTeleportEvent.TeleportCause.PLUGIN);
    }

    /**
     * 当前线程能否直接操作这个实体（普通服务端即是否主线程）
     *
     * @param entity 实体
     * @return 能则 true
     */
    static boolean isOwnedByCurrentRegion(Entity entity) {
        return FoliaBridge.owns(entity);
    }

    /**
     * 当前线程能否直接操作这个坐标所在的区块（普通服务端即是否主线程）
     *
     * @param location 坐标
     * @return 能则 true
     */
    static boolean isOwnedByCurrentRegion(Location location) {
        return FoliaBridge.owns(location);
    }

    /**
     * 任务句柄
     */
    interface Task {
        /**
         * 取消任务，已执行完或已取消的不受影响
         */
        void cancel();

        /**
         * 是否已取消
         *
         * @return 是则 true
         */
        boolean isCancelled();
    }
}
