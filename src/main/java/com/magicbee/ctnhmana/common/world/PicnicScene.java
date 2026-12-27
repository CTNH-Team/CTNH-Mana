package com.magicbee.ctnhmana.common.world;

import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Objects;
import java.util.zip.InflaterInputStream;

/** tools/pack_picnic.py 的服务端读取端。只在首次接近野餐时加载，生成线程独立解压各自的片段。 */
final class PicnicScene {

    private static final int COLUMNS = ((Picnic.X & 15) + Picnic.WIDTH + 15) >> 4;
    private static final int ROWS = ((Picnic.Z & 15) + Picnic.DEPTH + 15) >> 4;
    private static final byte[][] SLICES = new byte[ROWS * COLUMNS][];
    private static final BlockState[] PALETTE;

    static {
        var stream = PicnicScene.class.getResourceAsStream("/data/ctnhmana/picnic/scene.dat");
        try (var in = new DataInputStream(Objects.requireNonNull(stream, "Missing picnic scene.dat"))) {
            if (in.readInt() != 0x504B4E31 || in.readUnsignedShort() != Picnic.WIDTH ||
                    in.readUnsignedShort() != Picnic.HEIGHT || in.readUnsignedShort() != Picnic.DEPTH ||
                    in.readUnsignedShort() != (Picnic.X & 15) || in.readUnsignedShort() != (Picnic.Z & 15)) {
                throw new IOException("Repack picnic scene for the current chunk alignment");
            }
            // 解析蓝图自带的方块状态（朝向、台阶、树叶距离等），只解析一次。
            PALETTE = new BlockState[in.readUnsignedShort()];
            for (int i = 0; i < PALETTE.length; i++) {
                PALETTE[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), in.readUTF(), false)
                        .blockState();
            }
            for (int i = 0; i < SLICES.length; i++) {
                SLICES[i] = new byte[in.readInt()];
                in.readFully(SLICES[i]);
            }
        } catch (IOException | CommandSyntaxException e) {
            throw new IllegalStateException("Invalid picnic scene", e);
        }
    }

    private PicnicScene() {}

    static void place(ChunkAccess chunk) {
        var origin = chunk.getPos();
        int index = (origin.z - (Picnic.Z >> 4)) * COLUMNS + origin.x - (Picnic.X >> 4);
        int x = origin.getMinBlockX(), z = origin.getMinBlockZ();
        var pos = new BlockPos.MutableBlockPos();
        try (var in = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(SLICES[index])))) {
            // 片内位置为 YYYY YYYY ZZZZ XXXX，连续的同类方块合并为一段。
            for (int runs = in.readUnsignedShort(); runs > 0; runs--) {
                int start = in.readUnsignedShort();
                int end = start + in.readUnsignedShort();
                var state = PALETTE[in.readUnsignedByte()];
                for (int i = start; i < end; i++) {
                    pos.set(x + (i & 15), Picnic.Y + (i >> 8), z + ((i >> 4) & 15));
                    chunk.setBlockState(pos, state, false);
                }
            }
            // 旗帜图案在区块转为完整区块时由原版恢复。
            for (int i = in.readUnsignedShort(); i != 0xFFFF; i = in.readUnsignedShort()) {
                var tag = TagParser.parseTag(in.readUTF());
                tag.putInt("x", x + (i & 15));
                tag.putInt("y", Picnic.Y + (i >> 8));
                tag.putInt("z", z + ((i >> 4) & 15));
                chunk.setBlockEntityNbt(tag);
            }
        } catch (IOException | CommandSyntaxException e) {
            throw new IllegalStateException("Invalid picnic slice " + origin, e);
        }
    }
}
