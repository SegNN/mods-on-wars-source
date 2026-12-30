package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

final class InspectionCrew {
   private final Map<UUID, InspectionCrew.VisualPlayer> players = new HashMap<>();
   private PlayerRenderer normal;
   private PlayerRenderer slim;
   private final Map<RenderType, BufferBuilder> reusableBuffers = new HashMap<>();
   private RenderTarget silhouette;
   static boolean seenNormal;
   static boolean seenSlim;
   static boolean seenArmor;
   static boolean seenStanding;

   private void init() {
      if (this.normal == null) {
         Minecraft mc = Minecraft.getInstance();
         EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
         Context context = new Context(dispatcher, mc.getItemRenderer(), mc.getBlockRenderer(), dispatcher.getItemInHandRenderer(), mc.getResourceManager(), mc.getEntityModels(), mc.font);
         this.normal = renderer(context, false);
         this.slim = renderer(context, true);
      }
   }

   private static PlayerRenderer renderer(Context context, boolean slim) {
      return new PlayerRenderer(context, slim) {
         protected void renderNameTag(AbstractClientPlayer player, Component text, PoseStack pose, MultiBufferSource buffers, int light) {
         }
      };
   }

   void draw(CompoundTag tag, Matrix4f transform, Matrix4f projection, RenderTarget target, float alpha, boolean hit) {
      this.init();
      GameProfile profile = NbtUtils.readGameProfile(tag);
      if (profile != null) {
         InspectionCrew.VisualPlayer player = this.players.computeIfAbsent(profile.getId(), id -> new InspectionCrew.VisualPlayer(profile));
         player.update(tag);
         PoseStack stack = new PoseStack();
         stack.mulPoseMatrix(transform);
         LinkedHashMap<RenderType, BufferBuilder> buffers = new LinkedHashMap<>();
         MultiBufferSource source = typex -> {
            BufferBuilder bufferx = buffers.get(typex);
            if (bufferx == null) {
               bufferx = this.reusableBuffers.computeIfAbsent(typex, k -> new BufferBuilder(k.bufferSize()));
               bufferx.begin(typex.mode(), typex.format());
               buffers.put(typex, bufferx);
            }

            return bufferx;
         };
         if (player.getModelName().equals("slim")) {
            seenSlim = true;
         } else {
            seenNormal = true;
         }

         seenStanding = seenStanding | tag.getBoolean("Standing");
         seenArmor = seenArmor | !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
         (player.getModelName().equals("slim") ? this.slim : this.normal).render(player, player.yBodyRot, 0.0F, stack, source, 15728880);
         ShaderInstance shader = IvfClientEvents.inspectionCrewShader();
         if (this.silhouette == null) {
            this.silhouette = new TextureTarget(target.width, target.height, true, Minecraft.ON_OSX);
         } else if (this.silhouette.width != target.width || this.silhouette.height != target.height) {
            this.silhouette.resize(target.width, target.height, Minecraft.ON_OSX);
         }

         RenderSystem.depthMask(true);
         this.silhouette.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         this.silhouette.clear(Minecraft.ON_OSX);
         this.silhouette.copyDepthFrom(target);
         this.silhouette.bindWrite(true);

         for (Entry<RenderType, BufferBuilder> entry : buffers.entrySet()) {
            RenderType type = entry.getKey();
            RenderedBuffer buffer = entry.getValue().end();
            if (type.format() != DefaultVertexFormat.NEW_ENTITY) {
               buffer.release();
            } else {
               type.setupRenderState();
               this.silhouette.bindWrite(false);
               RenderSystem.setProjectionMatrix(projection, VertexSorting.ORTHOGRAPHIC_Z);
               RenderSystem.enableBlend();
               RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
               RenderSystem.enableDepthTest();
               RenderSystem.depthFunc(515);
               RenderSystem.depthMask(true);
               RenderSystem.enableCull();
               RenderSystem.setShader(() -> shader);
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               shader.safeGetUniform("Hit").set(hit ? 1.0F : 0.0F);
               BufferUploader.drawWithShader(buffer);
               type.clearRenderState();
            }
         }

         target.bindWrite(true);
         RenderSystem.disableCull();
         RenderSystem.enableDepthTest();
         RenderSystem.depthFunc(515);
         RenderSystem.depthMask(hit);
         RenderSystem.enableBlend();
         RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
         RenderSystem.setShader(IvfClientEvents::inspectionCrewCompositeShader);
         RenderSystem.setShaderTexture(0, this.silhouette.getColorTextureId());
         RenderSystem.setShaderTexture(1, this.silhouette.getDepthTextureId());
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
         BufferBuilder quad = Tesselator.getInstance().getBuilder();
         quad.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
         quad.vertex(-1.0, -1.0, 0.0).uv(0.0F, 0.0F).endVertex();
         quad.vertex(1.0, -1.0, 0.0).uv(1.0F, 0.0F).endVertex();
         quad.vertex(1.0, 1.0, 0.0).uv(1.0F, 1.0F).endVertex();
         quad.vertex(-1.0, 1.0, 0.0).uv(0.0F, 1.0F).endVertex();
         BufferUploader.drawWithShader(quad.end());
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.enableCull();
      }
   }

   void clear() {
      this.players.clear();
      this.reusableBuffers.clear();
      this.normal = this.slim = null;
      if (this.silhouette != null) {
         this.silhouette.destroyBuffers();
         this.silhouette = null;
      }
   }

   private static final class VisualMount extends ArmorStand {
      boolean standing;

      VisualMount() {
         super(Minecraft.getInstance().level, 0.0, 0.0, 0.0);
      }

      public boolean shouldRiderSit() {
         return !this.standing;
      }
   }

   private static final class VisualPlayer extends RemotePlayer {
      final PlayerInfo fallback;
      final InspectionCrew.VisualMount mount;
      int parts;
      Tag equipment;

      VisualPlayer(GameProfile profile) {
         super(Minecraft.getInstance().level, profile);
         this.fallback = new PlayerInfo(profile, false);
         this.mount = new InspectionCrew.VisualMount();
         this.startRiding(this.mount, true);
      }

      private boolean tracked() {
         return Minecraft.getInstance().getConnection() != null && Minecraft.getInstance().getConnection().getPlayerInfo(this.getUUID()) != null;
      }

      public ResourceLocation getSkinTextureLocation() {
         return this.tracked() ? super.getSkinTextureLocation() : this.fallback.getSkinLocation();
      }

      public String getModelName() {
         return this.tracked() ? super.getModelName() : this.fallback.getModelName();
      }

      public ResourceLocation getCloakTextureLocation() {
         return this.tracked() ? super.getCloakTextureLocation() : this.fallback.getCapeLocation();
      }

      public boolean isModelPartShown(PlayerModelPart part) {
         return (this.parts & part.getMask()) != 0;
      }

      void update(CompoundTag tag) {
         this.parts = tag.getInt("ModelParts");
         this.tickCount = tag.getInt("Age");
         this.setMainArm(tag.getBoolean("LeftHanded") ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
         this.yBodyRot = this.yBodyRotO = tag.getFloat("BodyYaw");
         this.mount.yBodyRot = this.mount.yBodyRotO = this.yBodyRot;
         this.mount.standing = tag.getBoolean("Standing");
         this.yHeadRot = this.yHeadRotO = tag.getFloat("HeadYaw");
         this.setXRot(tag.getFloat("Pitch"));
         this.xRotO = this.getXRot();
         Tag list = tag.get("Equipment");
         if (list != this.equipment) {
            this.equipment = list;

            for (EquipmentSlot slot : EquipmentSlot.values()) {
               this.setItemSlot(slot, ItemStack.EMPTY);
            }

            for (Tag entry : tag.getList("Equipment", 10)) {
               CompoundTag item = (CompoundTag)entry;
               this.setItemSlot(EquipmentSlot.byName(item.getString("Slot")), ItemStack.of(item));
            }
         }
      }
   }
}
