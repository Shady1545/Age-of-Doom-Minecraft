package io.github.shady1545.ageofdoom;

import io.github.shady1545.ageofdoom.visuals.DoomEffect;
import io.netty.buffer.Unpooled;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import javax.imageio.ImageIO;
import mvhc.pack.PackCheck;
import mvhc.pack.Packs;
import mvhc.runtime.HealthKeep;
import net.minecraft.SharedConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;

public final class DoomChecks {
    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if ("pack".equals(args[0])) {
            Path root = Path.of(args[1]);
            require(Files.isRegularFile(root.resolve("pack.json")), "Missing " + root.resolve("pack.json"));
            Map<String, byte[]> archive = new TreeMap<>();
            try (var paths = Files.walk(root)) {
                for (var path : paths.filter(Files::isRegularFile).toList())
                    archive.put(root.relativize(path).toString().replace(File.separatorChar, '/'), Files.readAllBytes(path));
            }
            validate(archive);
            var issues = PackCheck.folder(root);
            require(issues.isEmpty(), "Core PackCheck: " + issues);
            var hero = com.google.gson.JsonParser.parseString(Files.readString(root.resolve("heroes/doom_v1.json"))).getAsJsonObject();
            require(HealthKeep.proportional(hero), "Doom must keep health ratio");
            for (float hp : new float[] {0, 1, 10, 20}) {
                float suited = HealthKeep.rescaled(hp, 20, 100);
                require(suited == hp * 5 && HealthKeep.rescaled(suited, 100, 20) == hp,
                        "Health ratio failed at " + hp);
            }
            System.out.println("Doom pack passed Core checks: " + archive.size() + " files");
            return;
        }
        checkNetwork();
        checkModel(Path.of(args[2]));
        var fixture = new HashMap<String, byte[]>();
        fixture.put("pack.json", "{\"name\":\"Doom test\",\"format\":4,\"mvhc_min\":\"2.2.0\"}".getBytes());
        fixture.put("heroes/doom_v1.json", "{\"id\":\"doom_v1\",\"name\":\"Test\"}".getBytes());
        validate(fixture);
        fixture.put("heroes/doom_v1.json", "{\"id\":\"doom_v1\",\"name\":\"Test\",\"appearance\":{\"mode\":\"skin\",\"texture\":\"ageofdoom:textures/missing.png\"}}".getBytes());
        try {
            validate(fixture);
            throw new AssertionError("Missing skin was not detected");
        } catch (IllegalStateException expected) {
            require(expected.getMessage().contains("missing.png"), expected.getMessage());
            System.out.println("Valid fixture accepted and missing texture rejected");
        }
    }

    private static void validate(Map<String,byte[]> archive) {
        List<Packs.Issue> issues = new ArrayList<>();
        var pack = Packs.loadArchive("ageofdoom", archive, issues);
        require(pack != null && !pack.failed && issues.isEmpty(), "Archive: " + issues);
        require(pack.meta != null && pack.meta.has("format") && pack.meta.get("format").getAsInt() == 4,
                "Expected format 4");
        require(pack.of(Packs.Section.HEROES).containsKey("doom_v1"), "Missing heroes/doom_v1.json");
        issues.addAll(Packs.validate("ageofdoom", pack.meta, pack.data, archive));
        require(issues.isEmpty(), "Core issues: " + issues);
    }

    private static void checkNetwork() {
        for (var kind : DoomEffect.Kind.values()) {
            var fx = new DoomEffect(UUID.randomUUID(), kind, 345, 15,
                new Vec3(1,2,3), new Vec3(.5,.25,0), 1.5f, 76);
            var buf = new FriendlyByteBuf(Unpooled.buffer());
            try {
                DoomEffect.CODEC.encode(buf, fx);
                require(fx.equals(DoomEffect.CODEC.decode(buf)) && !buf.isReadable(), "Codec " + kind);
                require(fx.at(2).equals(new Vec3(2,2.5,3)), "Motion");
                require(fx.stop().id().equals(fx.id()), "Stop identity");
            } finally { buf.release(); }
        }
        System.out.println("All four effect messages round-tripped");
    }

    private static void checkModel(Path root) throws IOException {
        for (int i = 0; i < 4; i++) {
            var image = ImageIO.read(root.resolve("textures/entity/doom_" + i + ".png").toFile());
            require(image.getWidth() == 2048 && image.getHeight() == 2048, "Texture " + i);
        }
        for (int lod = 0; lod < 2; lod++) {
            try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(
                    Files.newInputStream(root.resolve("doom_" + lod + ".mesh.gz")))))) {
                require(in.readInt() == 0x414f4431, "Mesh header");
                int groups = in.readInt(), bones = 0, total = 0;
                for (int i=0; i<groups; i++) {
                    int bone=in.readUnsignedByte(), texture=in.readUnsignedByte(), size=in.readInt();
                    require(bone < 6 && texture < 4 && size > 0 && size % 3 == 0, "Invalid batch");
                    bones |= 1 << bone;
                    total += size/3;
                    for (int n=0; n<size*8; n++) require(Float.isFinite(in.readFloat()), "Invalid vertex");
                }
                require(bones == 63 && total < (lod == 0 ? 30000 : 7000) && in.read() == -1, "LOD " + lod);
                System.out.println("LOD " + lod + " passed: " + total + " triangles, six pivots");
            }
        }
    }
}
