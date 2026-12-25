package com.grahambartley.totalstorage.render;

import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.terminal.HighlightedContainer;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.OptionalDouble;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;

public final class ContainerHighlightRenderer {
  private static final double SWELL = 0.002;

  private ContainerHighlightRenderer() {}

  public static void register() {
    ClientTickEvents.END_CLIENT_TICK.register(client -> ContainerHighlights.tick());
    WorldRenderEvents.AFTER_ENTITIES.register(ContainerHighlightRenderer::renderNetwork);
    WorldRenderEvents.AFTER_TRANSLUCENT.register(ContainerHighlightRenderer::renderLocated);
  }

  private static void renderNetwork(WorldRenderContext context) {
    if (ContainerHighlights.isShowing() && !ContainerHighlights.showsLocated()) {
      render(context, RenderLayer.getLines());
    }
  }

  private static void renderLocated(WorldRenderContext context) {
    if (!ContainerHighlights.showsLocated()) {
      return;
    }
    render(context, SeeThroughLines.LAYER);
    if (context.consumers() instanceof VertexConsumerProvider.Immediate immediate) {
      immediate.draw(SeeThroughLines.LAYER);
    }
  }

  private static void render(WorldRenderContext context, RenderLayer layer) {
    final VertexConsumerProvider consumers = context.consumers();
    final MatrixStack matrices = context.matrixStack();
    if (consumers == null || matrices == null) {
      return;
    }
    final Vec3d camera = context.camera().getPos();
    final VertexConsumer lines = consumers.getBuffer(layer);
    final BlockView world = context.world();
    matrices.push();
    matrices.translate(-camera.x, -camera.y, -camera.z);
    for (final HighlightedContainer container : ContainerHighlights.showing()) {
      drawOutline(matrices, lines, world, camera, container);
    }
    matrices.pop();
  }

  private static void drawOutline(
      MatrixStack matrices,
      VertexConsumer lines,
      BlockView world,
      Vec3d camera,
      HighlightedContainer container) {
    final ContainerRole role = container.role();
    final int colour = ContainerOutline.colour(role);
    final Box footprint = ContainerOutline.footprint(world, container.container()).expand(SWELL);
    if (ContainerOutline.hasSolidEdges(role)) {
      drawBox(matrices, lines, footprint, colour);
    }
    drawSegments(matrices, lines, ContainerOutline.segments(role, footprint, camera), colour);
  }

  private static void drawSegments(
      MatrixStack matrices,
      VertexConsumer lines,
      List<ContainerOutline.Segment> segments,
      int colour) {
    final MatrixStack.Entry entry = matrices.peek();
    final float red = channel(colour, 16);
    final float green = channel(colour, 8);
    final float blue = channel(colour, 0);
    final float alpha = channel(colour, 24);
    for (final ContainerOutline.Segment segment : segments) {
      final Vec3d normal = segment.normal();
      for (final Vec3d end : List.of(segment.from(), segment.to())) {
        lines
            .vertex(entry, (float) end.x, (float) end.y, (float) end.z)
            .color(red, green, blue, alpha)
            .normal(entry, (float) normal.x, (float) normal.y, (float) normal.z);
      }
    }
  }

  private static void drawBox(MatrixStack matrices, VertexConsumer lines, Box box, int colour) {
    WorldRenderer.drawBox(
        matrices,
        lines,
        box,
        channel(colour, 16),
        channel(colour, 8),
        channel(colour, 0),
        channel(colour, 24));
  }

  private static float channel(int argb, int shift) {
    return (argb >>> shift & 0xFF) / 255.0f;
  }

  private static final class SeeThroughLines {
    private static final int BUFFER_SIZE = 1536;

    private static final RenderPhase.Layering NO_DEPTH_TEST =
        new RenderPhase.Layering(
            "total-storage:no_depth_test",
            RenderSystem::disableDepthTest,
            RenderSystem::enableDepthTest);

    private static final RenderLayer LAYER =
        RenderLayer.of(
            "total-storage:lines_through_blocks",
            VertexFormats.LINES,
            VertexFormat.DrawMode.LINES,
            BUFFER_SIZE,
            RenderLayer.MultiPhaseParameters.builder()
                .program(RenderPhase.LINES_PROGRAM)
                .lineWidth(new RenderPhase.LineWidth(OptionalDouble.empty()))
                .transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY)
                .writeMaskState(RenderPhase.COLOR_MASK)
                .depthTest(RenderPhase.ALWAYS_DEPTH_TEST)
                .layering(NO_DEPTH_TEST)
                .cull(RenderPhase.DISABLE_CULLING)
                .build(false));
  }
}
