package com.irondrone.client;

import com.google.common.collect.ImmutableList;
import com.irondrone.entity.ManpadsGunnerAnim;
import com.irondrone.entity.ManpadsGunnerEntity;
import com.irondrone.entity.ManpadsGunnerPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ManpadsGunnerModel extends HumanoidModel<ManpadsGunnerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("irondrone", "manpads_gunner"), "main");
    ManpadsGunnerPose.Kit kit;
    final Quaternionf turn = new Quaternionf();
    final Vector3f grip = new Vector3f();
    private static final float HEAD_MAX = (float) (Math.PI * 4.0 / 9.0);
    private static final Vector3f GRIP_POLE = new Vector3f(ManpadsGunnerPose.POLE_GRIP[0], ManpadsGunnerPose.POLE_GRIP[1], ManpadsGunnerPose.POLE_GRIP[2]);
    private static final CubeDeformation ELBOW_INSET = new CubeDeformation(-0.1F);
    private final ModelPart rightUpper;
    private final ModelPart rightFore;
    private final ModelPart leftUpper;
    private final ModelPart leftFore;
    private final ManpadsGunnerAnim.Frame frame = new ManpadsGunnerAnim.Frame();

    public ManpadsGunnerModel(ModelPart root) {
        super(root);
        this.rightUpper = root.getChild("right_upper");
        this.rightFore = this.rightUpper.getChild("fore");
        this.leftUpper = root.getChild("left_upper");
        this.leftFore = this.leftUpper.getChild("fore");
        this.rightArm.visible = this.leftArm.visible = false;
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        for (boolean right : new boolean[]{true, false}) {
            float[] s = right ? ManpadsGunnerPose.RIGHT_SHOULDER : ManpadsGunnerPose.LEFT_SHOULDER;
            PartDefinition upper = root.addOrReplaceChild(
                right ? "right_upper" : "left_upper",
                CubeListBuilder.create().texOffs(40, 32).mirror(!right).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                PartPose.offset(s[0], s[1], s[2])
            );
            upper.addOrReplaceChild(
                "fore",
                CubeListBuilder.create().texOffs(40, 48).mirror(!right).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 7.0F, 4.0F, ELBOW_INSET),
                PartPose.offset(0.0F, 4.0F, 0.0F)
            );
        }

        return LayerDefinition.create(mesh, 64, 64);
    }

    protected Iterable<ModelPart> bodyParts() {
        return ImmutableList.of(this.body, this.rightUpper, this.leftUpper, this.rightLeg, this.leftLeg, this.hat);
    }

    public void setupAnim(ManpadsGunnerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float pt = ageInTicks - entity.tickCount;
        this.kit = ManpadsGunnerPose.of(entity.kind);
        ManpadsGunnerAnim.frame(
            this.kit,
            entity.phase(),
            entity.phaseTime(pt),
            entity.raised(pt),
            Mth.clamp(this.head.yRot, (float) (-Math.PI * 4.0 / 9.0), (float) (Math.PI * 4.0 / 9.0)),
            this.head.xRot,
            entity.frozenYaw(),
            entity.frozenPitch(),
            ageInTicks,
            this.frame
        );
        this.turn.set(this.frame.turn);
        this.grip.set(this.frame.grip);
        this.head.yRot = this.frame.headYaw;
        this.head.xRot = this.frame.headPitch;
        this.hat.copyFrom(this.head);
        float[] legs = ManpadsGunnerPose.STEP_LEGS;
        this.leftLeg.xRot = this.leftLeg.xRot + legs[0] * this.frame.stance;
        this.leftLeg.zRot = this.leftLeg.zRot + legs[1] * this.frame.stance;
        this.rightLeg.xRot = this.rightLeg.xRot + legs[2] * this.frame.stance;
        this.rightLeg.zRot = this.rightLeg.zRot + legs[3] * this.frame.stance;
        ik(this.rightUpper, this.rightFore, ManpadsGunnerPose.RIGHT_SHOULDER, this.frame.grip, GRIP_POLE, 4.5F);
        ik(this.leftUpper, this.leftFore, ManpadsGunnerPose.LEFT_SHOULDER, this.frame.left, this.frame.leftPole, this.frame.leftFore);
    }

    private static void ik(ModelPart upper, ModelPart fore, float[] shoulder, Vector3f target, Vector3f pole, float foreLen) {
        float u = 4.0F;
        float full = u + foreLen;
        Vector3f j = new Vector3f(shoulder[0], shoulder[1], shoulder[2]);
        Vector3f d = new Vector3f(target).sub(j);
        float n = d.length();
        if (n > full - 0.05F) {
            j.add(new Vector3f(d).mul(Math.min(2.5F, n - full + 0.05F) / n));
            d.set(target).sub(j);
            n = d.length();
        }

        Vector3f dh = new Vector3f(d).div(Math.max(n, 1.0E-6F));
        n = Mth.clamp(n, Math.abs(u - foreLen) + 0.05F, full - 0.05F);
        float a = (u * u - foreLen * foreLen + n * n) / (2.0F * n);
        float h = Mth.sqrt(Math.max(0.0F, u * u - a * a));
        Vector3f p = new Vector3f(pole).sub(new Vector3f(dh).mul(pole.dot(dh)));
        if (p.length() < 1.0E-4F) {
            dh.cross(1.0F, 0.0F, 0.0F, p);
        }

        p.normalize();
        Vector3f elbow = new Vector3f(dh).mul(a).add(j).add(new Vector3f(p).mul(h));
        Vector3f yu = new Vector3f(elbow).sub(j).div(u);
        Vector3f toFist = new Vector3f(target).sub(elbow);
        Vector3f f = new Vector3f(toFist).sub(new Vector3f(yu).mul(toFist.dot(yu)));
        if (f.length() < 1.0E-4F) {
            Vector3f back = new Vector3f(p).negate();
            f.set(back).sub(new Vector3f(yu).mul(back.dot(yu)));
        }

        Vector3f zu = f.normalize().negate();
        Vector3f xu = new Vector3f(yu).cross(zu);
        upper.setPos(j.x, j.y, j.z);
        upper.setRotation((float)Mth.atan2(yu.z, zu.z), (float)Math.asin(Mth.clamp(-xu.z, -1.0F, 1.0F)), (float)Mth.atan2(xu.y, xu.x));
        fore.setRotation((float)Mth.atan2(zu.dot(toFist), yu.dot(toFist)), 0.0F, 0.0F);
    }
}
