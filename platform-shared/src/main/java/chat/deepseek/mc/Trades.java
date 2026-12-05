package chat.deepseek.mc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.Locale;
import java.util.Map;

/** Villager trade list + fuzzy item matching for the prompt. */
public final class Trades {

    private static final Map<String, String[]> ALIASES = Map.ofEntries(
            Map.entry("nether_wart", new String[]{"下界疣", "地狱疣", "nether wart"}),
            Map.entry("bread", new String[]{"面包", "bread"}),
            Map.entry("wheat", new String[]{"小麦", "wheat"}),
            Map.entry("potato", new String[]{"马铃薯", "土豆", "potato"}),
            Map.entry("carrot", new String[]{"胡萝卜", "carrot"}),
            Map.entry("beetroot", new String[]{"甜菜根", "beetroot"}),
            Map.entry("pumpkin", new String[]{"南瓜", "pumpkin"}),
            Map.entry("melon_slice", new String[]{"西瓜片", "melon"}),
            Map.entry("apple", new String[]{"苹果", "apple"}),
            Map.entry("emerald", new String[]{"绿宝石", "emerald"}),
            Map.entry("coal", new String[]{"煤炭", "煤", "coal"}),
            Map.entry("iron_ingot", new String[]{"铁锭", "铁", "iron"}),
            Map.entry("gold_ingot", new String[]{"金锭", "金", "gold"}),
            Map.entry("diamond", new String[]{"钻石", "diamond"}),
            Map.entry("book", new String[]{"书", "book"}),
            Map.entry("paper", new String[]{"纸", "paper"}),
            Map.entry("glass", new String[]{"玻璃", "glass"}),
            Map.entry("brick", new String[]{"砖", "brick"}),
            Map.entry("wool", new String[]{"羊毛", "wool"}),
            Map.entry("leather", new String[]{"皮革", "leather"}),
            Map.entry("chainmail_helmet", new String[]{"链甲", "chainmail"}),
            Map.entry("arrow", new String[]{"箭", "arrow"}),
            Map.entry("string", new String[]{"线", "string"}),
            Map.entry("rotten_flesh", new String[]{"腐肉", "rotten flesh"}),
            Map.entry("egg", new String[]{"鸡蛋", "蛋", "egg"}),
            Map.entry("cod", new String[]{"鳕鱼", "鱼", "cod"}),
            Map.entry("salmon", new String[]{"鲑鱼", "三文鱼", "salmon"}),
            Map.entry("rabbit", new String[]{"兔子", "兔肉", "rabbit"}),
            Map.entry("chicken", new String[]{"鸡肉", "chicken"}),
            Map.entry("beef", new String[]{"牛肉", "beef"}),
            Map.entry("porkchop", new String[]{"猪肉", "porkchop"}),
            Map.entry("bell", new String[]{"钟", "bell"}),
            Map.entry("saddle", new String[]{"鞍", "马鞍", "saddle"}),
            Map.entry("carpet", new String[]{"地毯", "carpet"}),
            Map.entry("banner", new String[]{"旗帜", "banner"}),
            Map.entry("quartz", new String[]{"石英", "quartz"}),
            Map.entry("glowstone", new String[]{"荧石", "萤石", "glowstone"}),
            Map.entry("prismarine_shard", new String[]{"海晶", "prismarine"}),
            Map.entry("lapis_lazuli", new String[]{"青金石", "lapis"}),
            Map.entry("redstone", new String[]{"红石", "redstone"}),
            Map.entry("gunpowder", new String[]{"火药", "gunpowder"}),
            Map.entry("sugar", new String[]{"糖", "sugar"}),
            Map.entry("spider_eye", new String[]{"蜘蛛眼", "spider eye"}),
            Map.entry("slime_ball", new String[]{"粘液球", "黏液球", "slime"}),
            Map.entry("ender_pearl", new String[]{"末影珍珠", "ender pearl"}),
            Map.entry("experience_bottle", new String[]{"经验瓶", "附魔之瓶", "experience bottle"}),
            Map.entry("name_tag", new String[]{"命名牌", "name tag"}),
            Map.entry("compass", new String[]{"指南针", "compass"}),
            Map.entry("clock", new String[]{"钟表", "clock"}),
            Map.entry("map", new String[]{"地图", "map"}),
            Map.entry("shears", new String[]{"剪刀", "shears"}),
            Map.entry("fishing_rod", new String[]{"鱼竿", "fishing rod"})
    );

    private Trades() {
    }

    /** Trade list plus a matched/unmatched hint, or null when the entity has no trades. */
    public static String context(Villager villager, String message) {
        MerchantOffers offers = villager.getOffers();
        if (offers == null || offers.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder("[交易] 这个村民的交易列表:");
        for (MerchantOffer offer : offers) {
            sb.append("\n- ").append(describe(offer));
        }
        if (message != null && !message.isBlank()) {
            String hit = match(offers, message);
            if (hit != null) {
                sb.append("\n[推荐] 玩家问到的商品：").append(hit)
                        .append("。回答时直接推荐并说明价格。");
            } else if (mentionsKnownItem(message)) {
                sb.append("\n[推荐] 玩家问的商品不在交易列表里。直接回答“我这里不卖”，不要编造。");
            }
        }
        return sb.toString();
    }

    private static String match(MerchantOffers offers, String message) {
        String text = normalize(message);
        for (MerchantOffer offer : offers) {
            if (mentions(offer.getResult(), text)
                    || mentions(offer.getBaseCostA(), text)
                    || mentions(offer.getCostB(), text)) {
                return describe(offer);
            }
        }
        return null;
    }

    private static boolean mentionsKnownItem(String message) {
        String text = normalize(message);
        for (String[] aliases : ALIASES.values()) {
            for (String alias : aliases) {
                if (text.contains(normalize(alias))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean mentions(ItemStack stack, String text) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (text.contains(path.replace('_', ' ')) || text.contains(path)) {
            return true;
        }
        String[] aliases = ALIASES.get(path);
        if (aliases != null) {
            for (String alias : aliases) {
                if (text.contains(normalize(alias))) {
                    return true;
                }
            }
        }
        String hover = normalize(stack.getHoverName().getString());
        return hover.length() >= 2 && text.contains(hover);
    }

    private static String describe(MerchantOffer offer) {
        StringBuilder sb = new StringBuilder();
        sb.append(count(offer.getBaseCostA())).append("x ").append(name(offer.getBaseCostA()));
        if (!offer.getCostB().isEmpty()) {
            sb.append(" + ").append(count(offer.getCostB())).append("x ").append(name(offer.getCostB()));
        }
        sb.append(" -> ").append(count(offer.getResult())).append("x ").append(name(offer.getResult()));
        return sb.toString();
    }

    private static int count(ItemStack stack) {
        return Math.max(1, stack.getCount());
    }

    private static String name(ItemStack stack) {
        return stack.getHoverName().getString();
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[\\s\\p{Punct}，。！？、；：]", "");
    }
}
