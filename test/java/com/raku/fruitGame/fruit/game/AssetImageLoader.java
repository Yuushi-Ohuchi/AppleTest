package com.raku.fruitGame.fruit.game;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * assets配下の画像を読み込むローダー。
 *
 * <p>IDE実行時はクラスパスとファイルシステムの両方を試し、
 * 見つかった画像をキャッシュします。</p>
 */
public final class AssetImageLoader {
    private static final Map<String, Image> CACHE =
            new ConcurrentHashMap<>();

    private AssetImageLoader() {
    }

    public static @Nullable Image load(
            @Nullable String resourcePath
    ) {
        if (resourcePath == null
                || resourcePath.isBlank()) {
            return null;
        }

        return CACHE.computeIfAbsent(
                resourcePath,
                AssetImageLoader::loadUncached
        );
    }

    private static @Nullable Image loadUncached(
            @NotNull String resourcePath
    ) {
        Image image = loadFromClasspath(resourcePath);

        if (image != null) {
            return image;
        }

        image = loadFromFileSystem(resourcePath);

        if (image == null) {
            System.err.println(
                    "画像を読み込めませんでした: "
                            + resourcePath
            );
        }

        return image;
    }

    private static @Nullable Image loadFromClasspath(
            @NotNull String resourcePath
    ) {
        String normalized =
                resourcePath.startsWith("/")
                        ? resourcePath.substring(1)
                        : resourcePath;

        try (InputStream stream =
                     AssetImageLoader.class
                             .getClassLoader()
                             .getResourceAsStream(normalized)) {
            if (stream == null) {
                return null;
            }

            return ImageIO.read(stream);
        } catch (IOException exception) {
            System.err.println(
                    "クラスパス上の画像を読み込めませんでした: "
                            + normalized
            );

            exception.printStackTrace();
            return null;
        }
    }

    private static @Nullable Image loadFromFileSystem(@NotNull String resourcePath) {
        String normalized = resourcePath.replace("/", File.separator);

        File[] candidates = {
                new File("src" + File.separator + "test" + File.separator + "resources" + File.separator + normalized),
                new File("src" + File.separator + "main" + File.separator + "resources" + File.separator + normalized),
                new File("src" + File.separator + "resources" + File.separator + normalized)
        };

        for (File candidate : candidates) {
            if (!candidate.isFile()) continue;
            try {
                Image image = ImageIO.read(candidate);
                if (image != null) return image;
            } catch (IOException exception) {
                System.err.println("画像の読込みに失敗しました: " + candidate.getAbsolutePath());
                exception.printStackTrace();
            }
        }
        return null;
    }
}