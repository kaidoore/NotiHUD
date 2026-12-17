package cl.notihud;

import java.util.List;
import cl.notihud.Misiones.Mision;

// Generado: misiones y premios (el datapack entrega los mismos)
class Datos {
    static final List<Mision> TODAS = List.of(
        new Mision(1,"SUPERVIVENCIA","Primera línea","Derrota 20 monstruos","stat","minecraft:mob_kills",20L,"minecraft:iron_sword","1× Escudo, 16× Filete, 2× Huevos con bacon, 5 niveles"),
        new Mision(2,"SUPERVIVENCIA","Hierro y fuego","Fabrica un peto de hierro","craft","minecraft:iron_chestplate",1L,"minecraft:iron_chestplate","2× Manzana dorada, 8× Hierro, 1× Mochila, 5 niveles"),
        new Mision(3,"SUPERVIVENCIA","Media hora viva","30 minutos sin morir","stat","minecraft:time_since_death",36000L,"minecraft:clock","3× Manzana dorada, 16× Chuleta, 1× Pergamino de regreso, 5 niveles"),
        new Mision(4,"SUPERVIVENCIA","Una hora viva","1 hora sin morir","stat","minecraft:time_since_death",72000L,"minecraft:totem_of_undying","1× Tótem, 16× Zanahoria dorada, 1× Piedra de salto, 10 niveles"),
        new Mision(5,"SUPERVIVENCIA","Tres horas vivo","3 horas sin morir","stat","minecraft:time_since_death",216000L,"minecraft:enchanted_golden_apple","1× Manzana encantada, 2× Tótem, 1× Mochila de hierro, 20 niveles"),
        new Mision(6,"SUPERVIVENCIA","Escudo de campeón","Fabrica un escudo","craft","minecraft:shield",1L,"minecraft:shield","12× Filete, 16× Flecha, 3 niveles"),
        new Mision(7,"SUPERVIVENCIA","Pesca del día","Pesca 20 peces","stat","minecraft:fish_caught",20L,"minecraft:fishing_rod","16× Salmón, 8× Botella de XP, 3× Pasta con albóndigas"),
        new Mision(8,"COMBATE","Cazador de zombis","Mata 30 zombis","kill","minecraft:zombie",30L,"minecraft:rotten_flesh","1× Espada de hierro, 16× Filete, 1× Espada larga de hierro, 5 niveles"),
        new Mision(9,"COMBATE","Arquero fantasma","Mata 20 esqueletos","kill","minecraft:skeleton",20L,"minecraft:bow","1× Arco, 48× Flecha, 1× Carcaj, 5 niveles"),
        new Mision(10,"COMBATE","Adiós, creepers","Mata 15 creepers","kill","minecraft:creeper",15L,"minecraft:gunpowder","2× Manzana dorada, 1× Escudo, 4× Bomba, 5 niveles"),
        new Mision(11,"COMBATE","Cazador de brujas","Mata 5 brujas","kill","minecraft:witch",5L,"minecraft:glass_bottle","16× Botella de XP, 2× Manzana dorada"),
        new Mision(12,"COMBATE","Mil cortes","Derrota 200 monstruos","stat","minecraft:mob_kills",200L,"minecraft:diamond_sword","4× Diamante, 3× Manzana dorada, 1× Espada larga de diamante, 10 niveles"),
        new Mision(13,"COMBATE","Ojo de ender","Mata 10 endermen","kill","minecraft:enderman",10L,"minecraft:ender_pearl","8× Perla de ender, 16× Zanahoria dorada, 5 niveles"),
        new Mision(14,"COMBATE","Fuego del Nether","Mata 10 blazes","kill","minecraft:blaze",10L,"minecraft:blaze_rod","3× Manzana dorada, 1× Fragmento de netherite, 10 niveles"),
        new Mision(15,"COMBATE","Huesos oscuros","Mata 5 wither skeletons","kill","minecraft:wither_skeleton",5L,"minecraft:wither_skeleton_skull","3× Diamante, 1× Tótem, 10 niveles"),
        new Mision(16,"COMBATE","Defensor de aldeas","Mata 20 saqueadores","kill","minecraft:pillager",20L,"minecraft:crossbow","1× Tótem, 16× Esmeralda, 8× Bomba, 10 niveles"),
        new Mision(17,"JEFES","Rey del End","Derrota al Dragón","kill","minecraft:ender_dragon",1L,"minecraft:dragon_head","8× Diamante, 2× Tótem, 1× Manzana encantada, 1× Mochila de diamante, 30 niveles"),
        new Mision(18,"JEFES","Wither caído","Derrota al Wither","kill","minecraft:wither",1L,"minecraft:nether_star","2× Lingote de netherite, 2× Tótem, 1× Faro, 30 niveles"),
        new Mision(19,"JEFES","Ignis","Derrota a Ignis","kill","cataclysm:ignis",1L,"minecraft:magma_block","6× Diamante, 1× Tótem, 4× Manzana dorada, 1× Mochila de oro, 25 niveles"),
        new Mision(20,"JEFES","El Harbinger","Derrota al Harbinger","kill","cataclysm:the_harbinger",1L,"minecraft:end_rod","6× Diamante, 1× Tótem, 4× Manzana dorada, 25 niveles"),
        new Mision(21,"JEFES","Monstruosidad","Derrota a la Monstruosidad","kill","cataclysm:netherite_monstrosity",1L,"minecraft:netherite_scrap","6× Diamante, 1× Tótem, 4× Manzana dorada, 25 niveles"),
        new Mision(22,"JEFES","Guardián del End","Derrota al Guardián","kill","cataclysm:ender_guardian",1L,"minecraft:obsidian","6× Diamante, 1× Tótem, 4× Manzana dorada, 25 niveles"),
        new Mision(23,"JEFES","El Leviatán","Derrota al Leviatán","kill","cataclysm:the_leviathan",1L,"minecraft:prismarine_shard","8× Diamante, 2× Tótem, 4× Manzana dorada, 30 niveles"),
        new Mision(24,"EXPLORACIÓN","Caminante","Camina 5 km","stat","minecraft:walk_one_cm",500000L,"minecraft:leather_boots","16× Filete, 1× Brújula, 1× Piedra de salto, 5 niveles"),
        new Mision(25,"EXPLORACIÓN","Maratón","Camina 50 km","stat","minecraft:walk_one_cm",5000000L,"minecraft:diamond_boots","32× Zanahoria dorada, 4× Perla de ender, 3× Piedra de salto, 15 niveles"),
        new Mision(26,"EXPLORACIÓN","Minero de lo profundo","Rompe 100 deepslate","mine","minecraft:deepslate",100L,"minecraft:iron_pickaxe","16× Hierro, 16× Filete, 5 niveles"),
        new Mision(27,"EXPLORACIÓN","Criador","Cría 20 animales","stat","minecraft:animals_bred",20L,"minecraft:wheat","16× Zanahoria dorada, 16× Pan, 2× Jamón glaseado, 5 niveles"),
        new Mision(28,"EXPLORACIÓN","Comerciante","Comercia 15 veces","stat","minecraft:traded_with_villager",15L,"minecraft:emerald","16× Esmeralda, 1× Manzana dorada, 5 niveles"),
        new Mision(29,"OFICIOS","Chef de campamento","Fabrica una olla de cocina","craft","farmersdelight:cooking_pot",1L,"farmersdelight:cooking_pot","8× Filete, 4× Filete con papas, 3 niveles"),
        new Mision(30,"OFICIOS","Mochilero","Fabrica una mochila","craft","sophisticatedbackpacks:backpack",1L,"sophisticatedbackpacks:backpack","1× Manzana dorada, 4× Hierro, 1× Mochila de hierro, 5 niveles"),
        new Mision(31,"OFICIOS","Viajero","Fabrica un waystone","craft","waystones:waystone",1L,"waystones:waystone","4× Perla de ender, 2× Piedra de salto, 3 niveles"),
        new Mision(32,"OFICIOS","Cuerda y bomba","Fabrica una bomba","craft","supplementaries:bomb",1L,"supplementaries:bomb","16× Flecha, 4× Hierro, 16× Cuerda, 3 niveles")
    );
}
