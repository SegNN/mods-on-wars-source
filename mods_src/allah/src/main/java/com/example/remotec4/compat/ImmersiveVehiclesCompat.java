package com.example.remotec4.compat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.BoundingBoxHitResult;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.blocks.components.ABlockBase.Axis;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.jsondefs.AJSONPartProvider;
import minecrafttransportsimulator.jsondefs.JSONCollisionGroup.CollisionType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

public final class ImmersiveVehiclesCompat {
    private static final double C4_MTS_DAMAGE_SCALE = 8.0;

    private ImmersiveVehiclesCompat() {
    }

    public static boolean isProxy(Entity entity) {
        return entity instanceof BuilderEntityExisting;
    }

    @Nullable
    public static ImmersiveVehiclesCompat.VehicleHit findHit(Level level, Vec3 start, Vec3 end, double surfaceOffset) {
        if (start.distanceToSqr(end) < 1.0E-10) {
            return null;
        } else {
            Point3D pathStart = point(start);
            Point3D pathEnd = point(end);
            BoundingBox bounds = new BoundingBox(pathStart, pathEnd);
            bounds.widthRadius += 2.0;
            bounds.heightRadius += 2.0;
            bounds.depthRadius += 2.0;
            List<AEntityF_Multipart<?>> candidates = new ArrayList<>();
            WrapperWorld.getWrapperFor(level).populateWithEntitiesInBounds(candidates, bounds);
            ImmersiveVehiclesCompat.VehicleHit modelHit = ImmersiveVehiclesMesh.findHit(candidates, start, end, surfaceOffset);
            if (modelHit != null) {
                return modelHit;
            } else {
                ImmersiveVehiclesCompat.VehicleHit closest = null;
                BoundingBox closestBox = null;
                AEntityF_Multipart<?> closestTarget = null;
                double closestDistance = Double.MAX_VALUE;

                for (AEntityF_Multipart<?> vehicle : candidates) {
                    if (vehicle.isValid) {
                        for (BoundingBox box : vehicle.allCollisionBoxes) {
                            if (isPhysical(box)) {
                                BoundingBoxHitResult intersection = box.getIntersection(pathStart, pathEnd);
                                if (intersection != null) {
                                    Vec3 hitPosition = vector(intersection.position);
                                    double distance = start.distanceToSqr(hitPosition);
                                    if (!(distance >= closestDistance)) {
                                        APart part = vehicle.getPartWithBox(box);
                                        AEntityF_Multipart<?> target = (AEntityF_Multipart<?>)(part != null ? part : vehicle);
                                        Vec3 worldNormal = normal(intersection.side);
                                        Point3D localAnchor = point(hitPosition.add(worldNormal.scale(surfaceOffset)))
                                            .subtract(target.position)
                                            .reOrigin(target.orientation);
                                        Point3D localNormal = point(worldNormal).reOrigin(target.orientation);
                                        closest = new ImmersiveVehiclesCompat.VehicleHit(
                                            target.uniqueUUID, hitPosition, vector(localAnchor), vector(localNormal).normalize(), ""
                                        );
                                        closestBox = box;
                                        closestTarget = target;
                                        closestDistance = distance;
                                    }
                                }
                            }
                        }
                    }
                }

                if (closest != null) {
                    ImmersiveVehiclesCompat.VehicleHit modelSurfaceHit = ImmersiveVehiclesMesh.findNearHit(
                        closestTarget, closestBox, closest.position(), end.subtract(start), surfaceOffset
                    );
                    if (modelSurfaceHit != null) {
                        return modelSurfaceHit;
                    }
                }

                return closest;
            }
        }
    }

    public static Map<UUID, Double> captureVehicleDamageForC4(ServerLevel level, Vec3 center, double radius) {
        if (radius <= 0.0) {
            return Map.of();
        } else {
            Point3D blastCenter = point(center);
            BoundingBox searchBounds = new BoundingBox(blastCenter, radius + 16.0, radius + 16.0, radius + 16.0);
            List<AEntityF_Multipart<?>> candidates = new ArrayList<>();
            WrapperWorld.getWrapperFor(level).populateWithEntitiesInBounds(candidates, searchBounds);
            Map<UUID, Double> damageBefore = new HashMap<>();

            for (AEntityF_Multipart<?> vehicle : candidates) {
                if (vehicle.isValid && vehicle.damageVar != null) {
                    damageBefore.put(vehicle.uniqueUUID, vehicle.damageVar.currentValue);
                }
            }

            return damageBefore;
        }
    }

    public static void damageVehiclesFromC4(ServerLevel level, Vec3 center, double radius, Map<UUID, Double> damageBefore) {
        if (!(radius <= 0.0)) {
            Map<UUID, Double> previousDamage = damageBefore == null ? Map.of() : damageBefore;
            Point3D blastCenter = point(center);
            BoundingBox searchBounds = new BoundingBox(blastCenter, radius + 16.0, radius + 16.0, radius + 16.0);
            List<AEntityF_Multipart<?>> candidates = new ArrayList<>();
            WrapperWorld.getWrapperFor(level).populateWithEntitiesInBounds(candidates, searchBounds);

            for (AEntityF_Multipart<?> vehicle : candidates) {
                if (vehicle.isValid && vehicle.damageVar != null) {
                    double distanceToSurfaceSqr = Double.POSITIVE_INFINITY;
                    if (vehicle.encompassingBox != null) {
                        distanceToSurfaceSqr = distanceToSurfaceSqr(center, vehicle.encompassingBox);
                    }

                    for (BoundingBox box : vehicle.allCollisionBoxes) {
                        distanceToSurfaceSqr = Math.min(distanceToSurfaceSqr, distanceToSurfaceSqr(center, box));
                    }

                    if (!(distanceToSurfaceSqr >= radius * radius)) {
                        double distanceToSurface = Math.sqrt(distanceToSurfaceSqr);
                        double impact = 1.0 - distanceToSurface / radius;
                        double desiredDamage = ((impact * impact + impact) * 7.0 * radius + 1.0) * 8.0;
                        int maxHealth = ((AJSONPartProvider)vehicle.definition).general.health;
                        if (maxHealth > 0) {
                            desiredDamage = Math.min(desiredDamage, maxHealth * 0.45);
                        }

                        double before = previousDamage.getOrDefault(vehicle.uniqueUUID, vehicle.damageVar.currentValue);
                        double currentDamage = vehicle.damageVar.currentValue;
                        double finalDamage = before + desiredDamage;
                        if (Math.abs(currentDamage - finalDamage) > 1.0E-6) {
                            vehicle.damageVar.setTo(finalDamage, true);
                        }
                    }
                }
            }
        }
    }

    private static double distanceToSurfaceSqr(Vec3 point, BoundingBox box) {
        double dx = Math.max(0.0, Math.abs(point.x - box.globalCenter.x) - box.widthRadius);
        double dy = Math.max(0.0, Math.abs(point.y - box.globalCenter.y) - box.heightRadius);
        double dz = Math.max(0.0, Math.abs(point.z - box.globalCenter.z) - box.depthRadius);
        return dx * dx + dy * dy + dz * dz;
    }

    private static boolean isPhysical(BoundingBox box) {
        return box.collisionTypes != null
            && (
                box.collisionTypes.contains(CollisionType.ENTITY)
                    || box.collisionTypes.contains(CollisionType.ATTACK)
                    || box.collisionTypes.contains(CollisionType.BULLET)
            );
    }

    private static Vec3 normal(Axis side) {
        return new Vec3(side.xOffset, side.yOffset, side.zOffset);
    }

    @Nullable
    public static ImmersiveVehiclesCompat.AttachmentPose getPose(
        Level level, UUID targetId, Vec3 localOffset, Vec3 localNormal, String objectName, float partialTick
    ) {
        if (!(WrapperWorld.getWrapperFor(level).getEntity(targetId) instanceof AEntityF_Multipart<?> target && target.isValid)) {
            return null;
        } else if (!objectName.isEmpty()) {
            return ImmersiveVehiclesMesh.getPose(target, objectName, localOffset, localNormal, partialTick);
        } else {
            RotationMatrix orientation = new RotationMatrix();
            target.getInterpolatedOrientation(orientation, partialTick);
            Point3D rotatedOffset = point(localOffset).rotate(orientation);
            double t = target.requiresDeltaUpdates() ? partialTick : 1.0;
            Vec3 position = new Vec3(
                Mth.lerp(t, target.prevPosition.x, target.position.x) + rotatedOffset.x,
                Mth.lerp(t, target.prevPosition.y, target.position.y) + rotatedOffset.y,
                Mth.lerp(t, target.prevPosition.z, target.position.z) + rotatedOffset.z
            );
            Matrix3f matrix = new Matrix3f(
                (float)orientation.m00,
                (float)orientation.m10,
                (float)orientation.m20,
                (float)orientation.m01,
                (float)orientation.m11,
                (float)orientation.m21,
                (float)orientation.m02,
                (float)orientation.m12,
                (float)orientation.m22
            );
            Vec3 normal = localNormal.lengthSqr() > 1.0E-6 ? localNormal.normalize() : new Vec3(0.0, 1.0, 0.0);
            Quaternionf faceRotation = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float)normal.x, (float)normal.y, (float)normal.z);
            Quaternionf rotation = new Quaternionf().setFromNormalized(matrix).mul(faceRotation).rotateY((float) Math.PI);
            return new ImmersiveVehiclesCompat.AttachmentPose(position, rotation);
        }
    }

    private static Point3D point(Vec3 value) {
        return new Point3D(value.x, value.y, value.z);
    }

    private static Vec3 vector(Point3D value) {
        return new Vec3(value.x, value.y, value.z);
    }

    public record AttachmentPose(Vec3 position, Quaternionf rotation) {
    }

    public record VehicleHit(UUID targetId, Vec3 position, Vec3 localOffset, Vec3 localNormal, String objectName) {
    }
}
