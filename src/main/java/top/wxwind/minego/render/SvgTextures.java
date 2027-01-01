package top.wxwind.minego.render;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import top.wxwind.minego.MineGo;
import top.wxwind.minego.layout.Rect;

/** Render-thread cache, keyed by vector source and physical display resolution. */
@EventBusSubscriber(modid = MineGo.MOD_ID, value = Dist.CLIENT)
public final class SvgTextures {
    private static final int LIMIT = 128, MAX_RESOLUTION = 256;
    private record Key(Object source, int width,int height,boolean mask,boolean gray) {}
    private static final Map<ResourceLocation, Svg> documents = new LinkedHashMap<>(16, .75f, true);
    private static final Map<Key, ResourceLocation> textures = new LinkedHashMap<>(16, .75f, true);
    private SvgTextures() {}

    static Svg resolve(ResourceLocation id) {
        Svg existing = documents.get(id);
        if (existing != null) return existing;
        try (var in = Minecraft.getInstance().getResourceManager().open(id)) {
            Svg result = Svg.parse(in.readAllBytes());
            documents.put(id, result);
            if (documents.size() > LIMIT) documents.remove(documents.keySet().iterator().next());
            return result;
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to load SVG " + id, ex);
        }
    }

    static void paint(Svg svg, PaintContext context, Rect square, int tint,boolean mask,boolean gray) {
        if (square.width() <= 0 || square.height() <= 0 || context.opacity() <= 0 || (tint >>> 24) == 0) return;
        Minecraft mc = Minecraft.getInstance();
        int resolution = Math.clamp((int)Math.ceil(square.width() * mc.getWindow().getGuiScale()), 1, MAX_RESOLUTION);
        int height=Math.clamp((int)Math.ceil(square.height()*mc.getWindow().getGuiScale()),1,MAX_RESOLUTION);
        Key key = new Key(svg.cacheKey(),resolution,height,mask,gray);
        ResourceLocation id = textures.get(key);
        if (id == null) {
            var image = svg.rasterize(resolution, height);
            NativeImage pixels = new NativeImage(resolution, height, false);
            DynamicTexture texture;
            try {
                for (int y = 0; y < height; y++) for (int x = 0; x < resolution; x++)
                {
                    int argb=image.getRGB(x,y);
                    int r=argb>>16&255,g=argb>>8&255,b=argb&255;
                    if (mask) r=g=b=255;
                    else if (gray) r=g=b=(299*r+587*g+114*b+500)/1000;
                    pixels.setPixelRGBA(x,y,(argb & 0xff000000) | b<<16 | g<<8 | r);
                }
                texture = new DynamicTexture(pixels);
            } catch (RuntimeException | Error ex) {
                pixels.close();
                throw ex;
            }
            texture.setFilter(true, false);
            try { id = mc.getTextureManager().register("minego_svg", texture); }
            catch (RuntimeException | Error ex) { texture.close(); throw ex; }
            textures.put(key, id);
            if (textures.size() > LIMIT) {
                // Finish any queued blit before releasing an older texture.
                context.graphics().flush();
                Key oldest = textures.keySet().iterator().next();
                mc.getTextureManager().release(textures.remove(oldest));
            }
        }
        context.tintedImage(id, square, resolution, height, tint);
    }

    @SubscribeEvent
    public static void reloadListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            var textureManager = Minecraft.getInstance().getTextureManager();
            for (var id : textures.values()) textureManager.release(id);
            textures.clear();
            documents.clear();
        });
    }
}
