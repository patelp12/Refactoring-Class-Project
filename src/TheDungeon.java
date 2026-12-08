package src;

import java.util.Scanner;

import src.enemies.*;
import src.player.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * A text-based adventure action game.
 *
 * Refactored: main() was split into small, single-purpose methods
 * (Extract Method), magic numbers became named constants, and the
 * empty catch block when spawning enemies was removed.
 *
 * @author Maas Lalani
 * @version 1.4 (refactored)
 */
public class TheDungeon
{
    /** The menu option for attacking. */
    public static final int ATTACK = 1;

    /** The menu option for using a potion. */
    public static final int USE_POTION = 2;

    /** The menu option for running away. */
    public static final int RUN = 3;

    /** The menu option for visiting the store. */
    public static final int VISIT_STORE = 4;

    /** The menu option for exiting the game. */
    public static final int EXIT = 5;

    /** The undefined menu option. */
    public static final int UNDEFINED = 6;

    /** The delay used for display messages. */
    public static final long DELAY = 2000;

    /** The maximum amount of gold an enemy can drop. */
    public static final int MAXIMUM_GOLD_DROP = 30;

    /** The coin / health penalty for running away. */
    public static final int PENALTY_FOR_RUNNING = 5;

    /** Percentage chance that an enemy drops a sword. */
    public static final int SWORD_DROP_CHANCE = 10;

    /** Percentage chance that an enemy drops armour. */
    public static final int ARMOUR_DROP_CHANCE = 10;

    /** Percentage chance that an enemy drops a health potion. */
    public static final int HEALTH_POTION_DROP_CHANCE = 50;

    /** The random number generator of this game. */
    public static final Random RANDOM = new Random();

    /** The way of gathering input of this game. */
    public static final Scanner SCANNER = new Scanner(System.in);

    /** Every enemy type that can spawn, grouped by tier. */
    private static final List<Class<? extends Enemy>> ENEMY_TYPES = Arrays.asList(
        // TIER 1
        Bat.class, Slime.class, Snake.class, Spider.class,
        // TIER 2
        Ghost.class, Goblin.class, Skeleton.class, Werewolf.class,
        // TIER 3
        Vampire.class, Warrior.class, Witch.class, Zombie.class,
        // TIER 4
        Dragon.class, Giant.class
    );

    /** How a single battle ended. */
    private enum BattleResult
    {
        WON, RAN_AWAY, QUIT
    }

    /**
     * The dungeon game.
     *
     * @param argument not used
     */
    public static void main(String[] argument)
    {
        Player player = new Player();

        clear();
        System.out.println("\fWelcome to the dungeon.");
        offerToLoadGame(player);

        while (true)
        {
            Enemy villain = spawnEnemy();
            BattleResult result = fight(player, villain);

            if (result == BattleResult.QUIT)
            {
                return;
            }
            if (result == BattleResult.WON)
            {
                rewardPlayer(player, villain);
            }
        }
    } // end of main(String[] argument)

    /**
     * Asks the player whether to load a saved game and loads it if so.
     */
    private static void offerToLoadGame(Player player)
    {
        System.out.print("Would you like to load your previous game? ");
        if (!CONFIRMATION.isConfirmation(SCANNER.nextLine()))
        {
            return;
        }

        System.out.print("\nWhat is your name? ");
        String name = SCANNER.nextLine().replaceAll("\\s+", "");
        player.setName(name);

        try
        {
            State.loadState(player);
        }
        catch (FileNotFoundException exception)
        {
            System.out.println("\nYour saved game was not found. Starting a new unsaved game.");
            delay();
        }
        catch (IOException exception)
        {
            System.out.println("Input from the keyboard could not be read. Please restart the game.");
        }
    } // end of offerToLoadGame(Player)

    /**
     * Creates a random enemy.
     */
    private static Enemy spawnEnemy()
    {
        Class<? extends Enemy> type = ENEMY_TYPES.get(RANDOM.nextInt(ENEMY_TYPES.size()));
        try
        {
            return type.getDeclaredConstructor().newInstance();
        }
        catch (ReflectiveOperationException exception)
        {
            throw new IllegalStateException("Could not create enemy " + type.getSimpleName(), exception);
        }
    } // end of spawnEnemy()

    /**
     * Runs the battle menu until the enemy is defeated, the player runs away,
     * or the player quits the game.
     */
    private static BattleResult fight(Player player, Enemy villain)
    {
        boolean ranAway = false;

        while (villain.getHealth() > 0)
        {
            printStatistics(player, villain);
            startBattle();

            Integer choice = readChoice();
            if (choice == null)
            {
                continue;
            }

            switch (choice)
            {
                case ATTACK:
                    attack(player, villain);
                    ranAway = false;
                    break;
                case USE_POTION:
                    usePotion(player);
                    break;
                case RUN:
                    runAway(player, villain);
                    ranAway = true;
                    break;
                case VISIT_STORE:
                    clear();
                    Store.printStore(player);
                    break;
                case EXIT:
                    exitGame(player);
                    return BattleResult.QUIT;
                case UNDEFINED:
                    System.out.println("Please choose one of menu items");
                    delay();
                    break;
                default:
                    break;
            }

            if (player.health() <= 0 && !offerRespawn(player))
            {
                return BattleResult.QUIT;
            }
        }

        return ranAway ? BattleResult.RAN_AWAY : BattleResult.WON;
    } // end of fight(Player, Enemy)

    /**
     * Reads the player's menu choice.
     *
     * @return the choice, or null if the input was not a number
     */
    private static Integer readChoice()
    {
        try
        {
            return Integer.parseInt(SCANNER.nextLine());
        }
        catch (NumberFormatException exception)
        {
            System.out.println("Invalid command, please try again.");
            return null;
        }
    } // end of readChoice()

    /**
     * The player and the enemy hit each other once.
     */
    private static void attack(Player player, Enemy villain)
    {
        int playerAttack = player.attack();
        int enemyAttack = villain.attack();

        System.out.println("\nYou dealt " + playerAttack + " damage.");
        System.out.println("You took " + enemyAttack + " damage.");

        villain.takeDamage(playerAttack);
        player.takeDamage(enemyAttack);

        delay();
    } // end of attack(Player, Enemy)

    /**
     * Drinks a potion if the player needs one and has one.
     */
    private static void usePotion(Player player)
    {
        if (player.health() > player.FULL_HEALTH - Player.POTION_HEALING)
        {
            System.out.println("\nYou are healthy, and do not need a potion.");
            delay();
            return;
        }

        if (player.getPotions() > 0)
        {
            player.usePotion();
            System.out.println("\nYou drank the potion. Health restored by: " + Player.POTION_HEALING + " HP");
        }
        else
        {
            System.out.println("You are out of potions.");
        }
        System.out.println("Current HP: " + player.health());

        delay();
    } // end of usePotion(Player)

    /**
     * Escapes from the enemy, paying a penalty in coins (or health if the
     * player is too poor).
     */
    private static void runAway(Player player, Enemy villain)
    {
        if (player.getPouch().getCoins() > PENALTY_FOR_RUNNING)
        {
            System.out.println("\n" + PENALTY_FOR_RUNNING + " coins were stolen by the " + villain.getName());
            player.getPouch().removeCoins(PENALTY_FOR_RUNNING);
        }
        else
        {
            System.out.println("\nThe enemy did " + PENALTY_FOR_RUNNING + " damage before you managed to escape");
            player.takeDamage(PENALTY_FOR_RUNNING);
        }

        System.out.println("\nYou successfully ran away!");
        delay();

        /* Ends the battle by dealing damage equal to the enemy's health. */
        villain.takeDamage(villain.getHealth());
    } // end of runAway(Player, Enemy)

    /**
     * Offers to save, then exits the game.
     */
    private static void exitGame(Player player)
    {
        clear();
        System.out.println("\fExiting game...");
        System.out.print("Would you like to save your progress? ");

        if (CONFIRMATION.isConfirmation(SCANNER.nextLine()))
        {
            State.saveState(player);
        }
    } // end of exitGame(Player)

    /**
     * Tells the player they died and asks whether to respawn.
     *
     * @return true if the player respawned, false if the game should end
     */
    private static boolean offerRespawn(Player player)
    {
        System.out.println("\nUh oh! You have died, game over.");
        System.out.print("Would you like to respawn? ");

        if (CONFIRMATION.isConfirmation(SCANNER.nextLine()))
        {
            player.reset();
            return true;
        }

        System.out.println("\nProgram terminated.");
        return false;
    } // end of offerRespawn(Player)

    /**
     * Rewards the player for defeating an enemy: a kill, some gold and
     * possibly an item.
     */
    private static void rewardPlayer(Player player, Enemy villain)
    {
        player.increaseEnemiesKilled();
        player.getPouch().addCoins(RANDOM.nextInt(MAXIMUM_GOLD_DROP));

        if (RANDOM.nextInt(100) < SWORD_DROP_CHANCE)
        {
            dropSword(player, villain);
        }
        else if (RANDOM.nextInt(100) < ARMOUR_DROP_CHANCE)
        {
            dropArmour(player, villain);
        }
        else if (RANDOM.nextInt(100) < HEALTH_POTION_DROP_CHANCE)
        {
            dropPotion(player, villain);
        }
    } // end of rewardPlayer(Player, Enemy)

    private static void dropSword(Player player, Enemy villain)
    {
        if (player.hasSword())
        {
            System.out.println("\nThe " + villain.getName() + " dropped a sword, but you already have one.");
        }
        else
        {
            player.addSword("metal");
            System.out.println("\nThe " + villain.getName() + " dropped a " + player.getSword().getName()
                + ".\nYour attack damage has now increased by " + player.getSword().getDamageIncrease() + ".");
        }
        delay();
    } // end of dropSword(Player, Enemy)

    private static void dropArmour(Player player, Enemy villain)
    {
        if (player.hasArmour())
        {
            System.out.println("\nThe " + villain.getName() + " dropped some armour, but you already have some.");
        }
        else
        {
            player.addArmour("iron");
            System.out.println("\nThe " + villain.getName() + " dropped " + player.getArmour().name()
                + ".\nYour damage taken has now decreased by " + player.getArmour().damageBlocked() + ".");
        }
        delay();
    } // end of dropArmour(Player, Enemy)

    private static void dropPotion(Player player, Enemy villain)
    {
        player.addPotions(1);
        System.out.println("\nThe " + villain.getName() + " dropped a health potion.");
        delay();
    } // end of dropPotion(Player, Enemy)

    /**
     * The battle prompt menu of this program.
     */
    public static void startBattle()
    {
        System.out.println("\n1. Attack.");
        System.out.println("2. Use potion.");
        System.out.println("3. Run!");
        System.out.println("4. Visit Store.");
        System.out.println("5. Exit Game.");

        System.out.print("\nChoice? ");
    } // end of startBattle()

    /**
     * Prints the statistics of this game, including the player's and enemy's state.
     */
    public static void printStatistics(Player player, Enemy villain)
    {
        clear();
        System.out.println("\f# A " + villain.getName() + " appeared #");

        System.out.println("\n# You have " + player.health() + " HP #");
        System.out.println("# Enemy has " + villain.getHealth() + " HP #");
        System.out.println("# Potions left: " + player.getPotions() + " #");
        System.out.println("# Pouch has " + player.getPouch().getCoins() + " coins #");
        System.out.println("# Enemies killed: " + player.enemiesKilled() + " #");

        if (player.hasSword())
        {
            System.out.println("\n# Sword type: " + player.getSword().getName() + " | hitpoints: " + player.getSword().getHitpoints() + "  #");
        }

        if (player.hasArmour())
        {
            System.out.println("\n# Armour type: " + player.getArmour().name() + " | Armour hitpoints: " + player.getArmour().hitpoints() + "  #");
        }
    } // end of printStatistics(Player, Enemy)

    /**
     * Puts thread to sleep to allow the user to read the display messages.
     */
    public static void delay()
    {
        try
        {
            Thread.sleep(DELAY);
        }
        catch (InterruptedException exception)
        {
            clear();
            System.out.println("\fThe game experienced an interrupted exception.");
            System.out.println("The game state was not saved.");
            System.out.println("Please restart the game.");

            System.exit(0);
        }
    } // end of delay()

    /**
     * Clears the current screen.
     */
    public static void clear()
    {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    } // end of clear()

} // end of class TheDungeon