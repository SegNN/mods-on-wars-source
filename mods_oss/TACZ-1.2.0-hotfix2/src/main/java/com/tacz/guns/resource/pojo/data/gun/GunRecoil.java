package com.tacz.guns.resource.pojo.data.gun;

import com.google.gson.annotations.SerializedName;
import org.apache.commons.math3.analysis.polynomials.PolynomialSplineFunction;

import javax.annotation.Nullable;

public class GunRecoil {
    private transient ImpulseCurve.Family family = ImpulseCurve.Family.OTHER;

    void configure(String ammo, int rpm) {
        family = ImpulseCurve.select(ammo, rpm);
    }

    @SerializedName("pitch")
    @Nullable
    private GunRecoilKeyFrame[] pitch;

    @SerializedName("yaw")
    @Nullable
    private GunRecoilKeyFrame[] yaw;

    public GunRecoilKeyFrame[] getPitch() {
        return pitch;
    }

    public void setPitch(@Nullable GunRecoilKeyFrame[] pitch) {
        this.pitch = pitch;
    }

    public GunRecoilKeyFrame[] getYaw() {
        return yaw;
    }

    public void setYaw(@Nullable GunRecoilKeyFrame[] yaw) {
        this.yaw = yaw;
    }

    /**
     * 返回经过随机取值、缩放后摄像机垂直后坐力的样条插值函数。
     *
     * @param modifier 配件对后坐力的修改
     * @return 样条插值函数
     */
    @Nullable
    public PolynomialSplineFunction genPitchSplineFunction(float modifier) {
        return ImpulseCurve.sample(pitch, modifier, family, false);
    }

    /**
     * 返回经过随机取值、缩放后摄像机水平后坐力的样条插值函数。
     *
     * @param modifier 配件对后坐力的修改
     * @return 样条插值函数
     */
    @Nullable
    public PolynomialSplineFunction genYawSplineFunction(float modifier) {
        return ImpulseCurve.sample(yaw, modifier, family, true);
    }

}
