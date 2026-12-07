package org.telegram.ui.Components;

import android.os.Build;

import org.telegram.messenger.SharedConfig;

/**
 * 13.4.x 把 {@code InstantCameraView} 拆成了 {@link InstantCameraViewBase} + {@link InstantCameraView2}，
 * 旧类被整体删除。Arkgram/NagramX 侧的若干处代码仍在引用旧类：
 *
 * <ul>
 *   <li>{@code ChatActivity implements ... InstantCameraView.Delegate}</li>
 *   <li>{@code ProfileActivity / SettingsActivity} 调用 {@link #allowBigSizeCameraDebug()}</li>
 * </ul>
 *
 * 这里保留一个纯兼容壳：不承载任何视图逻辑（运行时实例化的是 {@code InstantCameraViewBase.create()}），
 * 只提供旧类型名与旧静态方法，避免为了两处引用去回滚整个相机视图。
 */
public final class InstantCameraView {

    private static final int[] ALLOW_BIG_CAMERA_WHITELIST = {
            285904780,  // XIAOMI (Redmi Note 7)
            -1394191079  // samsung a31
    };

    private InstantCameraView() {
    }

    /**
     * 旧 {@code InstantCameraView.Delegate}，与新基类的 Delegate 方法集一致。
     * 直接继承可以保证 {@code ChatActivity} 的实现同时满足两边。
     */
    public interface Delegate extends InstantCameraViewBase.Delegate {
    }

    /** 圆视频是否允许大画幅（原 {@code InstantCameraView.allowBigSizeCameraDebug()} 原样搬过来）。 */
    @Deprecated // used for old Camera1 API only
    public static boolean allowBigSizeCameraDebug() {
        int devicePerformanceClass = Math.max(SharedConfig.getDevicePerformanceClass(), SharedConfig.getLegacyDevicePerformanceClass());
        if (devicePerformanceClass == SharedConfig.PERFORMANCE_CLASS_HIGH) {
            return true;
        }
        int hash = (Build.MANUFACTURER + " " + Build.DEVICE).toUpperCase().hashCode();
        for (int i = 0; i < ALLOW_BIG_CAMERA_WHITELIST.length; ++i) {
            if (ALLOW_BIG_CAMERA_WHITELIST[i] == hash) {
                return true;
            }
        }
        return false;
    }
}
