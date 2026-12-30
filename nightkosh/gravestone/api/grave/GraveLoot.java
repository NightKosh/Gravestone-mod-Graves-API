package nightkosh.gravestone.api.grave;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * GraveStone mod
 *
 * @author NightKosh
 * @license Lesser GNU Public License v3 (http://www.gnu.org/licenses/lgpl.html)
 */
public record GraveLoot(Identifier table, long seed, CompoundTag context) {

    public static final Codec<GraveLoot> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                            Identifier.CODEC.fieldOf("LootTable").forGetter(GraveLoot::table),
                            Codec.LONG.fieldOf("LootTableSeed").forGetter(GraveLoot::seed),
                            CompoundTag.CODEC.fieldOf("Context").forGetter(GraveLoot::context))
                    .apply(instance, GraveLoot::new));

    private static final Map<Identifier, LootParamsFactory> FACTORIES = new ConcurrentHashMap<>();

    public static void register(Identifier table, LootParamsFactory factory) {
        FACTORIES.put(table, factory);
    }

    public Optional<List<ItemStack>> generate(ServerLevel level, BlockPos pos) {
        var factory = FACTORIES.get(table);
        if (factory != null) {
            var lootTable = level.getServer()
                    .reloadableRegistries()
                    .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, table));
            if (lootTable != LootTable.EMPTY) {
                return factory.create(level, pos, context)
                        .map(params -> lootTable.getRandomItems(params, RandomSource.create(seed)));
            }
        }
        return Optional.empty();
    }

    @FunctionalInterface
    public interface LootParamsFactory {
        Optional<LootParams> create(ServerLevel level, BlockPos pos, CompoundTag context);
    }

}
