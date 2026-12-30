"""Conservative moving-compound cast culling in a separate pinned build tree.

No shape, subshape ID, cast threshold, collector order or solver equation changes.
Also keeps Jolt's worker threads attached to the JVM: the stock desktop glue attached
and detached the calling thread around EVERY Java callback (contact validate/added/
persisted, activation), which on a worker thread is a full JVM thread registration.
Every patched file is rebuilt from the pinned upstream archive, so running this
again (or after changing it) never stacks a patch on an older one.
"""
import json
import sys
import zipfile
from pathlib import Path

ARCHIVE_ROOT = "JoltPhysics-sg260915/Jolt/"
BINDING_ROOT = "jolt-jni-6.1.1/src/main/native/"


def pristine(root, relative):
    if relative.startswith("glue/"):
        # The binding's own sources come from the jolt-jni archive the build scripts extracted the tree from.
        with zipfile.ZipFile(root.parents[1] / "native-diagnostics/jolt-jni-6.1.1.zip") as z:
            return z.read(BINDING_ROOT + relative).decode("utf-8")
    archive = root / "downloads/JoltPhysics-sg260915.zip"
    with zipfile.ZipFile(archive) as z:
        return z.read(ARCHIVE_ROOT + relative).decode("utf-8")


def replace_once(text, old, new, what):
    if text.count(old) != 1:
        raise RuntimeError("Pinned marker changed: " + what)
    return text.replace(old, new)


def patch_compound(text):
    start = text.index("void CompoundShape::sCastCompoundVsShape(")
    end = text.index("\nvoid CompoundShape::SaveBinaryState", start)
    function = text[start:end]
    bounds = r'''	// IVF: reject only leaves whose full linear sweep cannot reach the target.
	// Dispatch receives the cast in target COM LOCAL space. Transform2 is only
	// for reporting world-space hits; applying it here would compare different frames.
	// Keep the complete [0,1] path: initial overlaps and negative collector fractions
	// must still reach the exact narrow phase in their original order.
	// Immutable process-wide control compares the SAME compiled DLL on/off.
	static const bool cull_enabled = []() { const char *mode = std::getenv("IVF_COMPOUND_CULL"); return mode == nullptr || mode[0] != '0'; }();
	AABox target_bounds;
	if (cull_enabled) {
	target_bounds = inShape->GetWorldSpaceBounds(Mat44::sIdentity(), inScale);
	float coordinate_scale = max(1.0f, max(max(inShapeCast.mShapeWorldBounds.mMin.Abs().ReduceMax(), inShapeCast.mShapeWorldBounds.mMax.Abs().ReduceMax()),
		max(max(target_bounds.mMin.Abs().ReduceMax(), target_bounds.mMax.Abs().ReduceMax()), inShapeCast.mDirection.Abs().ReduceMax())));
	float padding = max(0.001f, inShapeCastSettings.mCollisionTolerance) + max(0.0f, inShapeCastSettings.mExtraConvexRadius) + 32.0f * FLT_EPSILON * coordinate_scale;
	target_bounds.ExpandBy(Vec3::sReplicate(padding));
	}

	// IVF: a vehicle hull is a static compound of hundreds of leaves, and the target
	// here is usually ONE leaf of the other body (its own tree already picked it).
	// Scanning every hull leaf per target leaf cost most of a landing step. The hull's
	// own tree yields a superset of the leaves the test below accepts (node bounds
	// contain the leaves, a transformed box contains the transformed leaf, extra
	// padding covers float rounding). The candidates are then sorted, so the exact
	// per-leaf test, the narrow phase and the collector see the same leaves in the
	// same order as the full scan.
	const uint *candidates = nullptr;
	int candidate_count = n;
	if (cull_enabled && compound->GetSubType() == EShapeSubType::StaticCompound && inShapeCast.mScale == Vec3::sOne())
	{
		uint *selected = (uint *)JPH_STACK_ALLOC(n * sizeof(uint));
		AABox query = target_bounds;
		query.mMin -= Vec3::sMax(inShapeCast.mDirection, Vec3::sZero());
		query.mMax -= Vec3::sMin(inShapeCast.mDirection, Vec3::sZero());
		query.ExpandBy(Vec3::sReplicate(1.0e-4f + 64.0f * FLT_EPSILON * max(1.0f, max(query.mMin.Abs().ReduceMax(), query.mMax.Abs().ReduceMax()))));
		candidate_count = static_cast<const StaticCompoundShape *>(compound)->IvfSubShapesNear(inShapeCast.mCenterOfMassStart, query, selected);
		QuickSort(selected, selected + candidate_count);
		candidates = selected;
	}

'''
    loop_old = "\tfor (int i = 0; i < n; ++i)\n\t{\n"
    loop_new = "\tfor (int c = 0; c < candidate_count; ++c)\n\t{\n\t\tint i = candidates != nullptr? int(candidates[c]) : c;\n"
    cast_marker = "\t\tShapeCast shape_cast(shape.mShape, scale, transform, inShapeCast.mDirection);\n"
    cull = r'''		if (cull_enabled) {
		AABox swept_bounds = shape_cast.mShapeWorldBounds;
		swept_bounds.Encapsulate(AABox(swept_bounds.mMin + inShapeCast.mDirection, swept_bounds.mMax + inShapeCast.mDirection));
		if (!swept_bounds.Overlaps(target_bounds))
			continue;
		}
'''
    function = replace_once(function, "\t// Recurse to sub shapes\n", bounds + "\t// Recurse to sub shapes\n", "compound recurse")
    function = replace_once(function, loop_old, loop_new, "compound leaf loop")
    function = replace_once(function, cast_marker, cast_marker + cull, "compound leaf cast")
    text = text[:start] + function + text[end:]
    text = replace_once(text, "#include <Jolt/Jolt.h>\n", "#include <Jolt/Jolt.h>\n#include <cstdlib>\n", "compound include")
    return replace_once(text, "#include <Jolt/Physics/Collision/Shape/CompoundShape.h>\n",
                        "#include <Jolt/Physics/Collision/Shape/CompoundShape.h>\n#include <Jolt/Physics/Collision/Shape/StaticCompoundShape.h>\n#include <Jolt/Core/QuickSort.h>\n",
                        "compound header include")


def patch_static_header(text):
    declaration = r'''	// See: CompoundShape::GetIntersectingSubShapes
	virtual int						GetIntersectingSubShapes(const OrientedBox &inBox, uint *outSubShapeIndices, int inMaxSubShapeIndices) const override;
'''
    added = declaration + r'''
	/// IVF: indices (tree order) of every sub shape whose bounds, moved by inCenterOfMass (rotation and
	/// translation, unit scale), may overlap inBox. A superset: node bounds are conservative.
	int								IvfSubShapesNear(Mat44Arg inCenterOfMass, const AABox &inBox, uint *outSubShapeIndices) const;
'''
    return replace_once(text, declaration, added, "static compound declaration")


def patch_static_source(text):
    anchor = "void StaticCompoundShape::CollectTransformedShapes("
    implementation = r'''int StaticCompoundShape::IvfSubShapesNear(Mat44Arg inCenterOfMass, const AABox &inBox, uint *outSubShapeIndices) const
{
	struct Visitor
	{
		JPH_INLINE bool				ShouldAbort() const									{ return false; }
		JPH_INLINE bool				ShouldVisitNode(int inStackTop) const				{ return true; }

		JPH_INLINE int				VisitNodes(Vec4Arg inBoundsMinX, Vec4Arg inBoundsMinY, Vec4Arg inBoundsMinZ, Vec4Arg inBoundsMaxX, Vec4Arg inBoundsMaxY, Vec4Arg inBoundsMaxZ, UVec4 &ioProperties, int inStackTop)
		{
			// Box of each child in the target frame: centre moved by the transform, extent by |rotation|
			Vec4 half = Vec4::sReplicate(0.5f);
			Vec4 cx = (inBoundsMinX + inBoundsMaxX) * half, cy = (inBoundsMinY + inBoundsMaxY) * half, cz = (inBoundsMinZ + inBoundsMaxZ) * half;
			Vec4 ex = (inBoundsMaxX - inBoundsMinX) * half, ey = (inBoundsMaxY - inBoundsMinY) * half, ez = (inBoundsMaxZ - inBoundsMinZ) * half;
			Vec4 wx = mR[0][0] * cx + mR[0][1] * cy + mR[0][2] * cz + mT[0];
			Vec4 wy = mR[1][0] * cx + mR[1][1] * cy + mR[1][2] * cz + mT[1];
			Vec4 wz = mR[2][0] * cx + mR[2][1] * cy + mR[2][2] * cz + mT[2];
			Vec4 rx = mA[0][0] * ex + mA[0][1] * ey + mA[0][2] * ez;
			Vec4 ry = mA[1][0] * ex + mA[1][1] * ey + mA[1][2] * ez;
			Vec4 rz = mA[2][0] * ex + mA[2][1] * ey + mA[2][2] * ez;
			UVec4 overlap = UVec4::sAnd(UVec4::sAnd(Vec4::sLessOrEqual(wx - rx, mMax[0]), Vec4::sGreaterOrEqual(wx + rx, mMin[0])),
				UVec4::sAnd(UVec4::sAnd(Vec4::sLessOrEqual(wy - ry, mMax[1]), Vec4::sGreaterOrEqual(wy + ry, mMin[1])),
					UVec4::sAnd(Vec4::sLessOrEqual(wz - rz, mMax[2]), Vec4::sGreaterOrEqual(wz + rz, mMin[2]))));
			return CountAndSortTrues(overlap, ioProperties);
		}

		JPH_INLINE void				VisitShape(const SubShape &inSubShape, uint32 inSubShapeIndex)
		{
			mIndices[mCount++] = inSubShapeIndex;
		}

		Vec4						mR[3][3], mA[3][3], mT[3], mMin[3], mMax[3];
		uint *						mIndices;
		int							mCount = 0;
	};

	Visitor visitor;
	for (int row = 0; row < 3; ++row)
	{
		for (int column = 0; column < 3; ++column)
		{
			float value = inCenterOfMass(row, column);
			visitor.mR[row][column] = Vec4::sReplicate(value);
			visitor.mA[row][column] = Vec4::sReplicate(value < 0.0f? -value : value);
		}
		visitor.mT[row] = Vec4::sReplicate(inCenterOfMass(row, 3));
		visitor.mMin[row] = Vec4::sReplicate(inBox.mMin[row]);
		visitor.mMax[row] = Vec4::sReplicate(inBox.mMax[row]);
	}
	visitor.mIndices = outSubShapeIndices;
	WalkTree(visitor);
	return visitor.mCount;
}

'''
    return replace_once(text, anchor, implementation + anchor, "static compound collect")


def patch_physics_system_header(text):
    # Each CCD body is pulled from a shared counter; a job per body only lets the few
    # hull casts of a landing run side by side instead of one after another.
    return replace_once(text, "static constexpr int		cNumCCDBodiesPerJob = 4;", "static constexpr int		cNumCCDBodiesPerJob = 1;", "ccd job size")


def patch_glue_header(text):
    # Desktop branch: attach only a thread that is not attached yet (and only then detach it again).
    old = r"""#define ATTACH_CURRENT_THREAD(pVM, ppAttachEnv, attachedHere) \
    jint retCode = (pVM)->AttachCurrentThread((void **)(ppAttachEnv), NULL); \
    JPH_ASSERT(JNI_OK == retCode);
#define DETACH_CURRENT_THREAD(pVM, ppAttachEnv, attachedHere) \
    (pVM)->DetachCurrentThread();
"""
    new = r"""#define ATTACH_CURRENT_THREAD(pVM, ppAttachEnv, attachedHere) \
    bool attachedHere = false; \
    jint retCode = (pVM)->GetEnv((void **)(ppAttachEnv), JNI_VERSION_1_6); \
    if (JNI_EDETACHED == retCode) { \
        retCode = (pVM)->AttachCurrentThread((void **)(ppAttachEnv), NULL); \
        attachedHere = true; \
    } \
    JPH_ASSERT(JNI_OK == retCode);
#define DETACH_CURRENT_THREAD(pVM, ppAttachEnv, attachedHere) \
    if (attachedHere) { \
        (pVM)->DetachCurrentThread(); \
    }
"""
    return replace_once(text, old, new, "desktop attach macros")


def patch_thread_pool(text):
    old = r"""  (JNIEnv *, jclass, jint maxJobs, jint maxBarriers, jint numThreads) {
    JobSystemThreadPool * const pPool
            = new JobSystemThreadPool(maxJobs, maxBarriers, numThreads);
"""
    new = """  (JNIEnv *pEnv, jclass, jint maxJobs, jint maxBarriers, jint numThreads) {
    // IVF: workers stay attached (as daemons) for their whole life, so a Java callback from a job is a plain call.
    JavaVM *pVM;
    const jint vmCode = pEnv->GetJavaVM(&pVM);
    JPH_ASSERT(JNI_OK == vmCode); (void)vmCode;
    JobSystemThreadPool * const pPool = new JobSystemThreadPool();
    pPool->SetThreadInitFunction([pVM](int) {
        JNIEnv *pWorkerEnv;
        JavaVMAttachArgs args{JNI_VERSION_1_6, const_cast<char *>("Jolt worker"), nullptr};
        const jint code = pVM->AttachCurrentThreadAsDaemon((void **)&pWorkerEnv, &args);
        JPH_ASSERT(JNI_OK == code); (void)code;
    });
    pPool->SetThreadExitFunction([pVM](int) { pVM->DetachCurrentThread(); });
    pPool->Init(maxJobs, maxBarriers, numThreads);
"""
    return replace_once(text, old, new, "thread pool construction")


# Files of IVF's own added to the binding's glue (compiled with every other glue/**/*.cpp).
ADDITIONS = {
    "glue/ivf/IvfBodyReads.cpp": r"""/*
 * IVF: the pose and velocities of many bodies in one call, 13 doubles each: position (x, y, z), rotation (x, y, z, w),
 * linear velocity and angular velocity. The same values as Body.getPosition / getRotation / getLinearVelocity /
 * getAngularVelocity, without four JNI transitions and direct-buffer lookups per body. See ivf.physics.backend.NativeBodyReads.
 */
#include "Jolt/Jolt.h"
#include "Jolt/Physics/Body/Body.h"
#include <jni.h>

using namespace JPH;

extern "C" JNIEXPORT void JNICALL Java_ivf_physics_backend_NativeBodyReads_read0
  (JNIEnv *pEnv, jclass, jlongArray bodyVas, jint count, jdoubleArray store) {
    if (count <= 0) return;
    jlong * const pVas = static_cast<jlong *>(pEnv->GetPrimitiveArrayCritical(bodyVas, nullptr));
    jdouble * const pOut = static_cast<jdouble *>(pEnv->GetPrimitiveArrayCritical(store, nullptr));
    for (jint i = 0; i < count; ++i) {
        const Body * const pBody = reinterpret_cast<const Body *>(pVas[i]);
        jdouble * const o = pOut + 13 * i;
        const RVec3 p = pBody->GetPosition();
        o[0] = p.GetX(); o[1] = p.GetY(); o[2] = p.GetZ();
        const Quat q = pBody->GetRotation();
        o[3] = q.GetX(); o[4] = q.GetY(); o[5] = q.GetZ(); o[6] = q.GetW();
        const Vec3 v = pBody->GetLinearVelocity();
        o[7] = v.GetX(); o[8] = v.GetY(); o[9] = v.GetZ();
        const Vec3 w = pBody->GetAngularVelocity();
        o[10] = w.GetX(); o[11] = w.GetY(); o[12] = w.GetZ();
    }
    pEnv->ReleasePrimitiveArrayCritical(store, pOut, 0);
    pEnv->ReleasePrimitiveArrayCritical(bodyVas, pVas, JNI_ABORT);
}
""",
}


PATCHES = {
    "Physics/Collision/Shape/CompoundShape.cpp": patch_compound,
    "Physics/Collision/Shape/StaticCompoundShape.h": patch_static_header,
    "Physics/Collision/Shape/StaticCompoundShape.cpp": patch_static_source,
    "Physics/PhysicsSystem.h": patch_physics_system_header,
    "glue/glue.h": patch_glue_header,
    "glue/j/JobSystemThreadPool.cpp": patch_thread_pool,
}


def prepare(root):
    root = root.resolve()
    expected = Path(__file__).resolve().parents[2] / "build/native-ccd/jolt-jni-6.1.1"
    if root != expected.resolve():
        raise RuntimeError("CCD patches are restricted to the task build directory")
    native = root / "src/main/native"
    for relative, patch in PATCHES.items():
        updated = patch(pristine(root, relative))
        path = native / (relative if relative.startswith("glue/") else "Jolt/" + relative)
        if not path.exists() or path.read_text(encoding="utf-8") != updated:
            path.write_text(updated, encoding="utf-8", newline="\n")
    for relative, content in ADDITIONS.items():
        path = native / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.exists() or path.read_text(encoding="utf-8") != content:
            path.write_text(content, encoding="utf-8", newline="\n")
    (root.parent / "manifest.json").write_text(json.dumps({
        "binding": "stephengold/jolt-jni@6.1.1", "backend": "stephengold/JoltPhysics@sg260915",
        "precision": "double", "build": "Release without profiling",
        "policy": "conservative full-path moving-compound AABB culling, leaves found through the hull's own tree in their original order, one CCD body per job, JVM-attached worker threads, batched body state reads (IvfBodyReads)",
        "comparison_control": "IVF_COMPOUND_CULL=0 disables the culling (both the tree and the per-leaf test) in the same binary",
        "production_dependency_changed": False,
    }, indent=2), encoding="utf-8")


if __name__ == "__main__":
    prepare(Path(sys.argv[1]))
