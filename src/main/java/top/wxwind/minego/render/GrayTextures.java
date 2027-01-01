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

/** Grayscale copies of resource pack images. Retain the original alpha and release on reload. */
@EventBusSubscriber(modid = MineGo.MOD_ID, value = Dist.CLIENT)
public final class GrayTextures {
    private GrayTextures() {}
    private static final Map<ResourceLocation,ResourceLocation> cache = new LinkedHashMap<>(16,.75f,true);
    public static ResourceLocation resolve(PaintContext context,ResourceLocation source) {
        var existing = cache.get(source);
        Minecraft mc = Minecraft.getInstance();
        var manager = mc.getTextureManager();
        NativeImage original = manager.getTexture(source) instanceof DynamicTexture dynamic ? dynamic.getPixels() : null;
        if (existing!=null) {
            if (original==null) return existing;
            // A dynamic texture can change in place without changing its resource ID.
            if (manager.getTexture(existing) instanceof DynamicTexture copy && copy.getPixels()!=null
                    && copy.getPixels().getWidth()==original.getWidth() && copy.getPixels().getHeight()==original.getHeight()) {
                if (convert(original,copy.getPixels())) {
                    context.graphics().flush();
                    copy.upload();
                }
                return existing;
            }
            context.graphics().flush();
            manager.release(cache.remove(source));
        }
        NativeImage pixels;
        if (original!=null) {
            pixels = new NativeImage(original.getWidth(),original.getHeight(),true);
        } else {
            try (var stream = mc.getResourceManager().open(source)) {
                pixels = NativeImage.read(stream);
            } catch (IOException e) { return source; }
        }
        ResourceLocation id;
        try {
            convert(original==null ? pixels : original,pixels);
            id = manager.register("minego_gray",new DynamicTexture(pixels));
        } catch (RuntimeException | Error e) { pixels.close(); throw e; }
        cache.put(source,id);
        if (cache.size()>64) {
            context.graphics().flush();
            manager.release(cache.remove(cache.keySet().iterator().next()));
        }
        return id;
    }
    private static boolean convert(NativeImage source,NativeImage target) {
        boolean changed=false;
        for (int y=0; y<target.getHeight(); y++) for (int x=0; x<target.getWidth(); x++) {
            int abgr=source.getPixelRGBA(x,y);
            int light=(54*(abgr&255)+183*((abgr>>>8)&255)+19*((abgr>>>16)&255)+128)>>>8;
            int gray=(abgr&0xff000000) | light*0x010101;
            if (target.getPixelRGBA(x,y)!=gray) {
                target.setPixelRGBA(x,y,gray);
                changed=true;
            }
        }
        return changed;
    }
    @SubscribeEvent public static void reloadListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            cache.values().forEach(Minecraft.getInstance().getTextureManager()::release);
            cache.clear();
        });
    }
}
