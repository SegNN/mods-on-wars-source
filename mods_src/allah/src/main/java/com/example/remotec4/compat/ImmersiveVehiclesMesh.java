package com.example.remotec4.compat;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import minecrafttransportsimulator.baseclasses.AnimationSwitchbox;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.baseclasses.TransformationMatrix;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.jsondefs.AJSONPartProvider;
import minecrafttransportsimulator.jsondefs.JSONAnimatedObject;
import minecrafttransportsimulator.jsondefs.JSONAnimationDefinition;
import minecrafttransportsimulator.rendering.AModelParser;
import minecrafttransportsimulator.rendering.RenderableVertices;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3d;
import org.joml.Matrix3f;
import org.joml.Matrix4d;
import org.joml.Quaternionf;
import org.joml.Vector3d;

final class ImmersiveVehiclesMesh {
    private static final Map<String, List<ImmersiveVehiclesMesh.MeshObject>> MODELS = new ConcurrentHashMap<>();
    private static final double EPSILON = 1.0E-8;
    private static final double COLLISION_TO_MODEL_RANGE_SQR = 0.5625;
    private static final double STATIC_COLLISION_TO_MODEL_RANGE_SQR = 0.16000000000000003;

    private ImmersiveVehiclesMesh() {
    }

    @Nullable
    static ImmersiveVehiclesCompat.VehicleHit findHit(List<AEntityF_Multipart<?>> vehicles, Vec3 start, Vec3 end, double surfaceOffset) {
        ImmersiveVehiclesCompat.VehicleHit nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (AEntityF_Multipart<?> vehicle : vehicles) {
            if (vehicle.isValid) {
                ImmersiveVehiclesMesh.MeshContact contact = hitEntity(vehicle, start, end, surfaceOffset);
                if (contact != null && contact.distance() < nearestDistance) {
                    nearest = contact.hit();
                    nearestDistance = contact.distance();
                }

                for (APart part : vehicle.allParts) {
                    if (part.isValid) {
                        contact = hitEntity(part, start, end, surfaceOffset);
                        if (contact != null && contact.distance() < nearestDistance) {
                            nearest = contact.hit();
                            nearestDistance = contact.distance();
                        }
                    }
                }
            }
        }

        return nearest;
    }

    @Nullable
    static ImmersiveVehiclesCompat.VehicleHit findNearHit(AEntityF_Multipart<?> target, BoundingBox box, Vec3 hitPoint, Vec3 travel, double surfaceOffset) {
        if (target != null && box != null) {
            Set<String> variables = new HashSet<>();
            if (box.groupDef != null && box.groupDef.animations != null) {
                for (JSONAnimationDefinition animation : box.groupDef.animations) {
                    if (animation.variable != null) {
                        variables.add(animation.variable);
                    }
                }
            }

            if (box.definition != null && box.definition.variableName != null) {
                variables.add(box.definition.variableName);
            }

            String applyAfter = box.groupDef != null ? box.groupDef.applyAfter : null;
            String modelPath = ((AJSONPartProvider)target.definition).getModelLocation(target.subDefinition);
            if (modelPath != null && !modelPath.isEmpty()) {
                List<ImmersiveVehiclesMesh.MeshObject> objects = MODELS.computeIfAbsent(modelPath, ImmersiveVehiclesMesh::loadModel);
                Vector3d point = new Vector3d(hitPoint.x, hitPoint.y, hitPoint.z);
                if (!variables.isEmpty() || applyAfter != null) {
                    ImmersiveVehiclesCompat.VehicleHit animated = nearestSurface(
                        target, objects, point, travel, surfaceOffset, variables, applyAfter, true, 0.5625
                    );
                    if (animated != null) {
                        return animated;
                    }
                }

                return nearestSurface(target, objects, point, travel, surfaceOffset, variables, applyAfter, false, 0.16000000000000003);
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    @Nullable
    private static ImmersiveVehiclesCompat.VehicleHit nearestSurface(
        AEntityF_Multipart<?> target,
        List<ImmersiveVehiclesMesh.MeshObject> objects,
        Vector3d point,
        Vec3 travel,
        double surfaceOffset,
        Set<String> variables,
        @Nullable String applyAfter,
        boolean animatedOnly,
        double rangeSquared
    ) {
        ImmersiveVehiclesCompat.VehicleHit nearest = null;
        double nearestDistance = rangeSquared;

        for (ImmersiveVehiclesMesh.MeshObject object : objects) {
            JSONAnimatedObject definition = (JSONAnimatedObject)target.animatedObjectDefinitions.get(object.name());
            boolean matches = definition != null && matchesAnimation(object.name(), definition, variables, applyAfter);
            if (animatedOnly ? matches : definition == null || matches) {
                Matrix4d transform = transform(target, object.name(), 1.0F);
                if (transform != null && !(Math.abs(transform.determinant3x3()) < 1.0E-8)) {
                    Matrix4d inverse = new Matrix4d(transform).invertAffine();
                    float[] positions = object.positions();

                    for (int i = 0; i < positions.length; i += 9) {
                        Vector3d a = transform.transformPosition(vertex(positions, i));
                        Vector3d b = transform.transformPosition(vertex(positions, i + 3));
                        Vector3d c = transform.transformPosition(vertex(positions, i + 6));
                        Vector3d contact = closestPointOnTriangle(point, a, b, c);
                        double distance = contact.distanceSquared(point);
                        if (!(distance >= nearestDistance)) {
                            Vector3d normal = new Vector3d(b).sub(a).cross(new Vector3d(c).sub(a));
                            if (!(normal.lengthSquared() < 1.0E-8)) {
                                normal.normalize();
                                if (normal.dot(travel.x, travel.y, travel.z) > 0.0) {
                                    normal.negate();
                                }

                                Vector3d anchor = new Vector3d(contact).fma(surfaceOffset, normal);
                                Vector3d localAnchor = inverse.transformPosition(anchor);
                                Vector3d localNormal = inverse.normal(new Matrix3d()).transform(normal).normalize();
                                nearest = new ImmersiveVehiclesCompat.VehicleHit(
                                    target.uniqueUUID,
                                    new Vec3(contact.x, contact.y, contact.z),
                                    new Vec3(localAnchor.x, localAnchor.y, localAnchor.z),
                                    new Vec3(localNormal.x, localNormal.y, localNormal.z),
                                    object.name()
                                );
                                nearestDistance = distance;
                            }
                        }
                    }
                }
            }
        }

        return nearest;
    }

    private static boolean matchesAnimation(String objectName, JSONAnimatedObject object, Set<String> variables, @Nullable String applyAfter) {
        if (!objectName.equals(applyAfter) && (object.applyAfter == null || !object.applyAfter.equals(applyAfter))) {
            if (object.animations == null) {
                return false;
            } else {
                for (JSONAnimationDefinition animation : object.animations) {
                    if (animation.variable != null && variables.contains(animation.variable)) {
                        return true;
                    }
                }

                return false;
            }
        } else {
            return true;
        }
    }

    private static Vector3d vertex(float[] positions, int i) {
        return new Vector3d(positions[i], positions[i + 1], positions[i + 2]);
    }

    private static Vector3d closestPointOnTriangle(Vector3d p, Vector3d a, Vector3d b, Vector3d c) {
        Vector3d ab = new Vector3d(b).sub(a);
        Vector3d ac = new Vector3d(c).sub(a);
        Vector3d ap = new Vector3d(p).sub(a);
        double d1 = ab.dot(ap);
        double d2 = ac.dot(ap);
        if (d1 <= 0.0 && d2 <= 0.0) {
            return a;
        } else {
            Vector3d bp = new Vector3d(p).sub(b);
            double d3 = ab.dot(bp);
            double d4 = ac.dot(bp);
            if (d3 >= 0.0 && d4 <= d3) {
                return b;
            } else {
                double vc = d1 * d4 - d3 * d2;
                if (vc <= 0.0 && d1 >= 0.0 && d3 <= 0.0) {
                    return new Vector3d(a).fma(d1 / (d1 - d3), ab);
                } else {
                    Vector3d cp = new Vector3d(p).sub(c);
                    double d5 = ab.dot(cp);
                    double d6 = ac.dot(cp);
                    if (d6 >= 0.0 && d5 <= d6) {
                        return c;
                    } else {
                        double vb = d5 * d2 - d1 * d6;
                        if (vb <= 0.0 && d2 >= 0.0 && d6 <= 0.0) {
                            return new Vector3d(a).fma(d2 / (d2 - d6), ac);
                        } else {
                            double va = d3 * d6 - d5 * d4;
                            if (va <= 0.0 && d4 - d3 >= 0.0 && d5 - d6 >= 0.0) {
                                return new Vector3d(b).fma((d4 - d3) / (d4 - d3 + (d5 - d6)), new Vector3d(c).sub(b));
                            } else {
                                double divisor = 1.0 / (va + vb + vc);
                                return new Vector3d(a).fma(vb * divisor, ab).fma(vc * divisor, ac);
                            }
                        }
                    }
                }
            }
        }
    }

    @Nullable
    private static ImmersiveVehiclesMesh.MeshContact hitEntity(AEntityF_Multipart<?> target, Vec3 start, Vec3 end, double surfaceOffset) {
        String modelPath = ((AJSONPartProvider)target.definition).getModelLocation(target.subDefinition);
        if (modelPath != null && !modelPath.isEmpty()) {
            List<ImmersiveVehiclesMesh.MeshObject> objects = MODELS.computeIfAbsent(modelPath, ImmersiveVehiclesMesh::loadModel);
            ImmersiveVehiclesMesh.MeshContact nearest = null;
            double nearestDistance = Double.MAX_VALUE;

            for (ImmersiveVehiclesMesh.MeshObject object : objects) {
                Matrix4d transform = transform(target, object.name(), 1.0F);
                if (transform != null && !(Math.abs(transform.determinant3x3()) < 1.0E-8)) {
                    Matrix4d inverse = new Matrix4d(transform).invertAffine();
                    Vector3d localStart = inverse.transformPosition(new Vector3d(start.x, start.y, start.z));
                    Vector3d localEnd = inverse.transformPosition(new Vector3d(end.x, end.y, end.z));
                    if (intersectsBounds(object, localStart, localEnd)) {
                        float[] positions = object.positions();

                        for (int i = 0; i < positions.length; i += 9) {
                            double fraction = rayTriangle(localStart, localEnd, positions, i);
                            if (!(fraction < 0.0)) {
                                Vector3d localHit = new Vector3d(localEnd).sub(localStart).mul(fraction).add(localStart);
                                Vector3d worldHit = transform.transformPosition(new Vector3d(localHit));
                                double distance = start.distanceToSqr(worldHit.x, worldHit.y, worldHit.z);
                                if (!(distance >= nearestDistance)) {
                                    Vector3d edge1 = new Vector3d(
                                        positions[i + 3] - positions[i], positions[i + 4] - positions[i + 1], positions[i + 5] - positions[i + 2]
                                    );
                                    Vector3d edge2 = new Vector3d(
                                        positions[i + 6] - positions[i], positions[i + 7] - positions[i + 1], positions[i + 8] - positions[i + 2]
                                    );
                                    Vector3d localNormal = edge1.cross(edge2).normalize();
                                    Vector3d worldNormal = transform.normal(new Matrix3d()).transform(new Vector3d(localNormal)).normalize();
                                    if (worldNormal.dot(end.x - start.x, end.y - start.y, end.z - start.z) > 0.0) {
                                        localNormal.negate();
                                        worldNormal.negate();
                                    }

                                    Vector3d worldAnchor = new Vector3d(worldHit).fma(surfaceOffset, worldNormal);
                                    Vector3d localAnchor = inverse.transformPosition(worldAnchor);
                                    ImmersiveVehiclesCompat.VehicleHit hit = new ImmersiveVehiclesCompat.VehicleHit(
                                        target.uniqueUUID,
                                        new Vec3(worldHit.x, worldHit.y, worldHit.z),
                                        new Vec3(localAnchor.x, localAnchor.y, localAnchor.z),
                                        new Vec3(localNormal.x, localNormal.y, localNormal.z),
                                        object.name()
                                    );
                                    nearest = new ImmersiveVehiclesMesh.MeshContact(hit, distance);
                                    nearestDistance = distance;
                                }
                            }
                        }
                    }
                }
            }

            return nearest;
        } else {
            return null;
        }
    }

    @Nullable
    static ImmersiveVehiclesCompat.AttachmentPose getPose(
        AEntityF_Multipart<?> target, String objectName, Vec3 localAnchor, Vec3 localNormal, float partialTick
    ) {
        Matrix4d matrix = transform(target, objectName, partialTick);
        if (matrix == null) {
            return null;
        } else {
            Vector3d world = matrix.transformPosition(new Vector3d(localAnchor.x, localAnchor.y, localAnchor.z));
            RotationMatrix targetRotation = new RotationMatrix();
            target.getInterpolatedOrientation(targetRotation, partialTick);
            Quaternionf rotation = quaternion(targetRotation);
            AnimationSwitchbox switchbox = (AnimationSwitchbox)target.animatedObjectSwitchboxes.get(objectName);
            if (switchbox != null) {
                rotation.mul(quaternion(switchbox.rotation));
            }

            Vec3 normal = localNormal.lengthSqr() > 1.0E-8 ? localNormal.normalize() : new Vec3(0.0, 1.0, 0.0);
            rotation.mul(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float)normal.x, (float)normal.y, (float)normal.z));
            rotation.rotateY((float) Math.PI);
            return new ImmersiveVehiclesCompat.AttachmentPose(new Vec3(world.x, world.y, world.z), rotation);
        }
    }

    @Nullable
    private static Matrix4d transform(AEntityF_Multipart<?> target, String objectName, float partialTick) {
        RotationMatrix orientation = new RotationMatrix();
        target.getInterpolatedOrientation(orientation, partialTick);
        double t = target.requiresDeltaUpdates() ? partialTick : 1.0;
        Matrix4d matrix = new Matrix4d(
            orientation.m00,
            orientation.m10,
            orientation.m20,
            0.0,
            orientation.m01,
            orientation.m11,
            orientation.m21,
            0.0,
            orientation.m02,
            orientation.m12,
            orientation.m22,
            0.0,
            0.0,
            0.0,
            0.0,
            1.0
        );
        matrix.setTranslation(
            Mth.lerp(t, target.prevPosition.x, target.position.x),
            Mth.lerp(t, target.prevPosition.y, target.position.y),
            Mth.lerp(t, target.prevPosition.z, target.position.z)
        );
        matrix.scale(
            Mth.lerp(partialTick, target.prevScale.x, target.scale.x),
            Mth.lerp(partialTick, target.prevScale.y, target.scale.y),
            Mth.lerp(partialTick, target.prevScale.z, target.scale.z)
        );
        AnimationSwitchbox switchbox = (AnimationSwitchbox)target.animatedObjectSwitchboxes.get(objectName);
        if (switchbox != null) {
            if (!switchbox.runSwitchbox(partialTick, false)) {
                return null;
            }

            matrix.mul(matrix(switchbox.netMatrix));
        }

        return matrix;
    }

    private static Matrix4d matrix(TransformationMatrix m) {
        return new Matrix4d(m.m00, m.m10, m.m20, m.m30, m.m01, m.m11, m.m21, m.m31, m.m02, m.m12, m.m22, m.m32, m.m03, m.m13, m.m23, m.m33);
    }

    private static Quaternionf quaternion(RotationMatrix m) {
        return new Quaternionf()
            .setFromNormalized(
                new Matrix3f((float)m.m00, (float)m.m10, (float)m.m20, (float)m.m01, (float)m.m11, (float)m.m21, (float)m.m02, (float)m.m12, (float)m.m22)
            );
    }

    private static List<ImmersiveVehiclesMesh.MeshObject> loadModel(String path) {
        List<RenderableVertices> parsed;
        synchronized (AModelParser.class) {
            parsed = AModelParser.parseModel(path, true);
        }

        if (parsed == null) {
            return List.of();
        } else {
            List<ImmersiveVehiclesMesh.MeshObject> objects = new ArrayList<>();

            for (RenderableVertices object : parsed) {
                if (object.name != null && !object.name.isEmpty() && object.vertices != null && !object.isLines) {
                    FloatBuffer buffer = object.vertices.asReadOnlyBuffer();
                    int vertexCount = buffer.limit() / 8;
                    if (vertexCount >= 3 && vertexCount % 3 == 0) {
                        float[] positions = new float[vertexCount * 3];
                        double minX = Double.MAX_VALUE;
                        double minY = Double.MAX_VALUE;
                        double minZ = Double.MAX_VALUE;
                        double maxX = -Double.MAX_VALUE;
                        double maxY = -Double.MAX_VALUE;
                        double maxZ = -Double.MAX_VALUE;

                        for (int i = 0; i < vertexCount; i++) {
                            float x = buffer.get(i * 8 + 5);
                            float y = buffer.get(i * 8 + 6);
                            float z = buffer.get(i * 8 + 7);
                            positions[i * 3] = x;
                            positions[i * 3 + 1] = y;
                            positions[i * 3 + 2] = z;
                            minX = Math.min(minX, (double)x);
                            minY = Math.min(minY, (double)y);
                            minZ = Math.min(minZ, (double)z);
                            maxX = Math.max(maxX, (double)x);
                            maxY = Math.max(maxY, (double)y);
                            maxZ = Math.max(maxZ, (double)z);
                        }

                        objects.add(new ImmersiveVehiclesMesh.MeshObject(object.name, positions, minX, minY, minZ, maxX, maxY, maxZ));
                    }
                }
            }

            return List.copyOf(objects);
        }
    }

    private static boolean intersectsBounds(ImmersiveVehiclesMesh.MeshObject object, Vector3d start, Vector3d end) {
        double[] from = new double[]{start.x, start.y, start.z};
        double[] direction = new double[]{end.x - start.x, end.y - start.y, end.z - start.z};
        double[] min = new double[]{object.minX() - 0.001, object.minY() - 0.001, object.minZ() - 0.001};
        double[] max = new double[]{object.maxX() + 0.001, object.maxY() + 0.001, object.maxZ() + 0.001};
        double enter = 0.0;
        double exit = 1.0;

        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(direction[axis]) < 1.0E-8) {
                if (from[axis] < min[axis] || from[axis] > max[axis]) {
                    return false;
                }
            } else {
                double a = (min[axis] - from[axis]) / direction[axis];
                double b = (max[axis] - from[axis]) / direction[axis];
                enter = Math.max(enter, Math.min(a, b));
                exit = Math.min(exit, Math.max(a, b));
                if (enter > exit) {
                    return false;
                }
            }
        }

        return true;
    }

    private static double rayTriangle(Vector3d start, Vector3d end, float[] p, int i) {
        double dx = end.x - start.x;
        double dy = end.y - start.y;
        double dz = end.z - start.z;
        double e1x = p[i + 3] - p[i];
        double e1y = p[i + 4] - p[i + 1];
        double e1z = p[i + 5] - p[i + 2];
        double e2x = p[i + 6] - p[i];
        double e2y = p[i + 7] - p[i + 1];
        double e2z = p[i + 8] - p[i + 2];
        double px = dy * e2z - dz * e2y;
        double py = dz * e2x - dx * e2z;
        double pz = dx * e2y - dy * e2x;
        double determinant = e1x * px + e1y * py + e1z * pz;
        if (Math.abs(determinant) < 1.0E-8) {
            return -1.0;
        } else {
            double inverse = 1.0 / determinant;
            double tx = start.x - p[i];
            double ty = start.y - p[i + 1];
            double tz = start.z - p[i + 2];
            double u = (tx * px + ty * py + tz * pz) * inverse;
            if (!(u < 0.0) && !(u > 1.0)) {
                double qx = ty * e1z - tz * e1y;
                double qy = tz * e1x - tx * e1z;
                double qz = tx * e1y - ty * e1x;
                double v = (dx * qx + dy * qy + dz * qz) * inverse;
                if (!(v < 0.0) && !(u + v > 1.0)) {
                    double fraction = (e2x * qx + e2y * qy + e2z * qz) * inverse;
                    return fraction >= 0.0 && fraction <= 1.0 ? fraction : -1.0;
                } else {
                    return -1.0;
                }
            } else {
                return -1.0;
            }
        }
    }

    private record MeshContact(ImmersiveVehiclesCompat.VehicleHit hit, double distance) {
    }

    private record MeshObject(String name, float[] positions, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
    }
}
