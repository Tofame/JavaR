package com.javar.appearance;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PaperdollSystemTest {

    @Test
    void outfitPaletteContainsAll133ValidColors() {
        assertEquals(133, OutfitColorPalette.SIZE);
        assertNull(OutfitColorPalette.get(OutfitColorPalette.ORIGINAL));
        for (int i = 0; i < OutfitColorPalette.SIZE; i++) {
            assertNotNull(OutfitColorPalette.get(i));
        }
    }

    @Test
    void explicitFourChannelMaskRecolorsAllFourChannels() {
        BufferedImage base = new BufferedImage(4, 1, BufferedImage.TYPE_INT_ARGB);
        BufferedImage mask = new BufferedImage(4, 1, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 4; x++) {
            base.setRGB(x, 0, Color.WHITE.getRGB());
        }

        mask.setRGB(0, 0, new Color(255, 255, 0).getRGB()); // Yellow -> Head
        mask.setRGB(1, 0, new Color(255, 0, 0).getRGB());   // Red -> Primary
        mask.setRGB(2, 0, new Color(0, 255, 0).getRGB());   // Green -> Secondary
        mask.setRGB(3, 0, new Color(0, 0, 255).getRGB());   // Blue -> Detail

        OutfitColors colors = new OutfitColors(OutfitColorPalette.ORIGINAL, 20, 40, 60, 80);
        BufferedImage out = SpriteMaskProcessor.applyExplicitMask(base, mask, colors);

        assertEquals(colors.headColor().getRGB(), out.getRGB(0, 0));
        assertEquals(colors.primaryColor().getRGB(), out.getRGB(1, 0));
        assertEquals(colors.secondaryColor().getRGB(), out.getRGB(2, 0));
        assertEquals(colors.detailColor().getRGB(), out.getRGB(3, 0));
    }

    @Test
    void smartRecolorPreservesDarkOutlines() {
        BufferedImage img = new BufferedImage(2, 1, BufferedImage.TYPE_INT_ARGB);
        int outline = new Color(10, 10, 10).getRGB();
        img.setRGB(0, 0, outline);
        img.setRGB(1, 0, new Color(180, 180, 180).getRGB());

        BufferedImage recolored = SpriteMaskProcessor.recolorSmart(img, Color.BLUE, null, false);
        assertEquals(outline, recolored.getRGB(0, 0), "Dark outline must remain intact");
        Color tinted = new Color(recolored.getRGB(1, 0), true);
        assertTrue(tinted.getBlue() > tinted.getRed(), "Non-outline pixel should shift toward target tint");
    }

    @Test
    void compositorAppliesDirectionalHandDepthAndCachesResult() {
        // 4 cols x 3 rows of 2x2 frames => 8x6 sheet
        BufferedImage body = solidSheet(8, 6, Color.RED);
        BufferedImage leftHand = solidSheet(8, 6, Color.BLUE);

        Map<String, BufferedImage> store = new HashMap<>();
        store.put("body", body);
        store.put("lh", leftHand);

        PaperdollCompositor compositor = new PaperdollCompositor(store::get);
        PaperdollSpec spec = new PaperdollSpec(
                new PaperdollLayer("body", null, DirectionalDepth.ALWAYS_BELOW, 0, null, null, false),
                List.of(PaperdollLayer.simple("lh", DirectionalDepth.LEFT_HAND, 10, null)),
                OutfitColors.DEFAULT,
                1
        );

        BufferedImage sheet1 = compositor.compose(spec);
        BufferedImage sheet2 = compositor.compose(spec);
        assertSame(sheet1, sheet2, "Identical spec should hit LRU cache");
        assertEquals(1, compositor.cacheSize());

        // UP (col 0): left hand is BELOW body -> body (RED) wins
        assertEquals(Color.RED.getRGB(), PaperdollCompositor.extractFrame(sheet1, Direction.UP, 0).getRGB(0, 0));
        // DOWN (col 2): left hand is ABOVE body -> left hand (BLUE) wins
        assertEquals(Color.BLUE.getRGB(), PaperdollCompositor.extractFrame(sheet1, Direction.DOWN, 0).getRGB(0, 0));
    }

    private static BufferedImage solidSheet(int w, int h, Color color) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                img.setRGB(x, y, color.getRGB());
            }
        }
        return img;
    }
}
