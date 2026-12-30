package com.umutk.pulse.extras.gamehub

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.flow.update
import org.json.JSONObject

/*
 * The built-in games of Game Hub: all the games of Mega Games (the first fifty with a picture of their own, the others with a made one) (the author's own collection, one HTML page with three.js; about 1 MB in the app). Each is
 * a game of the shelf like any other and opens full screen in its own window; leaving the game comes back to the shelf. One switch in the shelf's
 * settings takes them off the shelf.
 */
internal object MegaGames {
    /** A built-in game: its id inside the page, its name, and whether it is one of the big ones (they start another way). */
    class Item(val id: String, val name: String, val big: Boolean = false, val icon: String = "", val cat: String = "")

    private val CURATED = listOf(
        Item("lostpath", "Lost Path", true, "🌲", "3D"),
        Item("blade", "Blade Arena", true), Item("nebula", "Nebula Voyager", true), Item("voxel", "VoxelCraft 3D", true), Item("calradia", "Calradia: Warband Conquest", true),
        Item("drift3d", "CyberDrift Highway", true), Item("spellmerge", "SpellMerge Dungeon", true), Item("fighter", "Neon Fighter 2D", true), Item("horde", "Horde Survivors", true),
        Item("bastion", "Bastion Defense", true), Item("dungeon", "Dungeon Delvers", true), Item("stress", "Stress Toys", true, "🫧", "STRESS"),
        Item("2048", "2048 Neon"), Item("tetris", "Tetris"), Item("sudoku", "Sudoku Mini"), Item("minesweeper", "Minesweeper"), Item("sokoban", "Sokoban"),
        Item("checkers", "Checkers"), Item("othello", "Othello"), Item("connect4", "Connect 4"), Item("battleship", "Battleship"), Item("bubble", "Bubble Shooter"), Item("samegame", "Same Game"),
        Item("pipes", "Pipe Mania"), Item("td", "Turret Defense"), Item("village", "Pixel Village"), Item("p3empire", "Empire"), Item("p3roads", "Road City"),
        Item("idle", "Idle Tycoon"), Item("p14_idle_cookie", "Cookie Factory"), Item("farm", "Cyber Farm"), Item("factory", "Factory Line"), 
        Item("snake", "Cyber Snake"), Item("pac", "Pellet Chase"), Item("pinball", "Neon Pinball"), Item("hillclimb", "Hill Climb"),
        Item("golf", "Mini Golf"), Item("pool", "8-Ball Pool"), Item("bowling", "Strike Bowling"), Item("racing", "Turbo Racer"), Item("invaders", "Space Invaders"),
        Item("asteroid", "Asteroid Miner"), Item("p4fps", "Neon Arena FPS"), Item("p4marble", "Marble Run 3D"), Item("runner3d", "3D Metro Dash"),
    )
    /** The rest of the games of the page (every mini game of Mega Games that was not picked first): the name, the picture mark and the group the page gives each. */
    private val EXTRA = listOf(
        Item("pong", "Retro Pong", icon = "🏓", cat = "ARCADE"),
        Item("flappy", "Cyber Bird", icon = "🐤", cat = "ARCADE"),
        Item("platformer", "Cloud Platformer", icon = "🪜", cat = "ARCADE"),
        Item("runner", "Canyon Runner", icon = "🏜️", cat = "ARCADE"),
        Item("party", "Fall Dash", icon = "👑", cat = "ARCADE"),
        Item("rps", "Rock Paper Scissors", icon = "✂️", cat = "ARCADE"),
        Item("reaction", "Reaction Test", icon = "⚡", cat = "ARCADE"),
        Item("shooter", "Space Defender", icon = "🚀", cat = "ACTION"),
        Item("siege", "Castle Defense", icon = "🏰", cat = "ACTION"),
        Item("missile", "Missile Command", icon = "🚀", cat = "ACTION"),
        Item("tron", "Tron Lightcycles", icon = "🏍️", cat = "ACTION"),
        Item("slingshot", "Sling Assault", icon = "🏹", cat = "ACTION"),
        Item("memory", "Memory Match", icon = "🃏", cat = "PUZZLE"),
        Item("ttt", "Tic-Tac-Toe AI", icon = "❌", cat = "PUZZLE"),
        Item("simon", "Simon Says", icon = "🎛️", cat = "PUZZLE"),
        Item("numberorder", "Number Order", icon = "1️⃣", cat = "PUZZLE"),
        Item("endzone", "Wasteland", icon = "☢️", cat = "STRATEGY"),
        Item("basket", "Hoop Master", icon = "🏀", cat = "SPORTS"),
        Item("darts", "Dart Master", icon = "🎯", cat = "SPORTS"),
        Item("space3d", "3D Warp Tunnel", icon = "🌌", cat = "3D"),
        Item("mancala", "Mancala", icon = "🕳️", cat = "PUZZLE"),
        Item("fifteen", "15 Puzzle", icon = "🔳", cat = "PUZZLE"),
        Item("boulder", "Boulder Dash", icon = "💎", cat = "PUZZLE"),
        Item("hanoi", "Tower of Hanoi", icon = "🗼", cat = "PUZZLE"),
        Item("shutbox", "Shut the Box", icon = "🎲", cat = "PUZZLE"),
        Item("wordsearch", "Word Search", icon = "🔍", cat = "PUZZLE"),
        Item("mathblitz", "Math Blitz", icon = "➗", cat = "PUZZLE"),
        Item("trivia", "Trivia Rush", icon = "💡", cat = "PUZZLE"),
        Item("sandbox", "Sandbox", icon = "⏳", cat = "PUZZLE"),
        Item("duckhunt", "Duck Hunt", icon = "🦆", cat = "ARCADE"),
        Item("bomber", "Bomber Maze", icon = "💣", cat = "ARCADE"),
        Item("gravity", "Gravity Flip", icon = "🪐", cat = "ARCADE"),
        Item("nightswarm", "Night Swarm", icon = "🧛", cat = "ACTION"),
        Item("lander", "Lunar Lander", icon = "🌙", cat = "ARCADE"),
        Item("artillery", "Artillery Duel", icon = "💥", cat = "ACTION"),
        Item("tinyrts", "Tiny RTS", icon = "🏴", cat = "ACTION"),
        Item("parking", "Parking Master", icon = "🅿️", cat = "ARCADE"),
        Item("airhockey", "Air Hockey", icon = "🏒", cat = "SPORTS"),
        Item("traffic", "Traffic Control", icon = "🚦", cat = "ARCADE"),
        Item("atc", "Air Traffic", icon = "🛫", cat = "ARCADE"),
        Item("plinko", "Plinko", icon = "🎯", cat = "ARCADE"),
        Item("blackjack", "Blackjack", icon = "🃏", cat = "ARCADE"),
        Item("stock", "Stock Trader", icon = "📈", cat = "ARCADE"),
        Item("barista", "Barista Rush", icon = "☕", cat = "ARCADE"),
        Item("fishing", "Fishing", icon = "🎣", cat = "ARCADE"),
        Item("burger", "Burger Chef", icon = "🍔", cat = "ARCADE"),
        Item("horse", "Horse Race", icon = "🐎", cat = "SPORTS"),
        // the rest of the page (every game of its list that was not above), with the mark, the group and the line the page gives it
        Item("p2nono", "Nonogram", icon = "🔲", cat = "PUZZLE"),
        Item("p2flow", "Flow Connect", icon = "🌈", cat = "PUZZLE"),
        Item("p2blocks", "Block Blast", icon = "🧱", cat = "PUZZLE"),
        Item("p2rush", "Park Exit", icon = "🚗", cat = "PUZZLE"),
        Item("p2pop", "Balloon Pop", icon = "🫧", cat = "ARCADE"),
        Item("p2subway", "Train Run", icon = "🚆", cat = "ARCADE"),
        Item("p2word", "Word Hunt", icon = "🔤", cat = "PUZZLE"),
        Item("p3cafe", "Cafe Chain", icon = "☕", cat = "SIMULATION"),
        Item("p3space", "Space Trader", icon = "🚀", cat = "STRATEGY"),
        Item("p5_archery", "Archery Master", icon = "🏹", cat = "SPORTS"),
        Item("p5_shootout", "Penalty Cup", icon = "🥅", cat = "SPORTS"),
        Item("p5_boxing", "Boxing King", icon = "🥊", cat = "ACTION"),
        Item("p5_angler", "Strait Fishing", icon = "🎣", cat = "SIMULATION"),
        Item("p5_rhythm", "Neon Lute Rhythm", icon = "🎵", cat = "ARCADE"),
        Item("p5_skate", "Snow Trick", icon = "🏂", cat = "SPORTS"),
        Item("p5_dungeon", "Dungeon Hunter", icon = "🗡️", cat = "RPG"),
        Item("p1_crossing", "Neon Crossing", icon = "🐸", cat = "ARCADE"),
        Item("p1_centipede", "Cyber Worm", icon = "🐛", cat = "ARCADE"),
        Item("p1_bombmaze", "Bomb Maze", icon = "💣", cat = "ACTION"),
        Item("p1_dig", "Tunnel Digger", icon = "⛏️", cat = "ARCADE"),
        Item("p1_lander", "Moon Lander", icon = "🚀", cat = "SIMULATION"),
        Item("p7_stack", "Neon Tower", icon = "🧱", cat = "ARCADE"),
        Item("p7_cake", "Cake Layer", icon = "🎂", cat = "ARCADE"),
        Item("p7_crane", "Crane Master", icon = "🏗️", cat = "ARCADE"),
        Item("p10_tubes", "Tube Sort", icon = "🧪", cat = "PUZZLE"),
        Item("p10_birds", "Bird Branches", icon = "🐦", cat = "PUZZLE"),
        Item("p10_balls", "Ball Tube", icon = "🔴", cat = "PUZZLE"),
        Item("p10_crates", "Mystery Crates", icon = "📦", cat = "PUZZLE"),
        Item("p10_potions", "Hidden Potions", icon = "⚗️", cat = "PUZZLE"),
        Item("p10_jars", "Candy Jar", icon = "🍬", cat = "PUZZLE"),
        Item("p13_bj_classic", "Blackjack Lounge", icon = "🃏", cat = "CARDS"),
        Item("p13_wd5", "Word Hunt 5", icon = "🔤", cat = "WORD"),
        Item("p13_wd4", "Word Hunt 4", icon = "🔡", cat = "WORD"),
        Item("p13_wd6", "Long Word", icon = "📏", cat = "WORD"),
        Item("p13_wdanimal", "Animal Zoo", icon = "🦁", cat = "WORD"),
        Item("p13_wdcity", "Turkey, Province by Province", icon = "🗺️", cat = "WORD"),
        Item("p13_wdfood", "Kitchen Secret", icon = "🍲", cat = "WORD"),
        Item("p13_wdblitz", "Word Blitz", icon = "⏱️", cat = "WORD"),
        Item("p13_wdduo", "Double Word", icon = "👯", cat = "WORD"),
        Item("p13_mil", "Who Wants a Million", icon = "💰", cat = "QUIZ"),
        Item("p13_mil_hist", "History Millionaire", icon = "🏛️", cat = "QUIZ"),
        Item("p13_mil_sci", "Science Ladder", icon = "🔬", cat = "QUIZ"),
        Item("p13_mil_geo", "World Tour Exam", icon = "🌍", cat = "QUIZ"),
        Item("p13_blitz_all", "Quiz Blitz", icon = "⚡", cat = "QUIZ"),
        Item("p13_blitz_sport", "Sports Frenzy", icon = "🏅", cat = "QUIZ"),
        Item("p13_riddle", "Riddle Time", icon = "🧩", cat = "QUIZ"),
        Item("p13_duel", "Quiz Duel", icon = "🥊", cat = "QUIZ"),
        Item("p13_duel_pro", "Master Duel", icon = "🦾", cat = "QUIZ"),
        Item("st_bubble", "Balloon Squish", icon = "🫧", cat = "STRESS"),
        Item("st_clicky", "Click Pen", icon = "🖊️", cat = "STRESS"),
        Item("st_sand", "Kinetic Sand", icon = "⏳", cat = "STRESS"),
        Item("st_dial", "Lock Dial", icon = "🔐", cat = "STRESS"),
        Item("st_stress", "Stress Ball", icon = "💗", cat = "STRESS"),
        Item("st_spring", "Spring Ball", icon = "⚽", cat = "STRESS"),
        Item("st_jelly", "Jelly Wave", icon = "🍮", cat = "STRESS"),
        Item("fc_match", "Word Match", icon = "🔗", cat = "QUIZ"),
        Item("fc_spell", "Spell It", icon = "🔤", cat = "QUIZ"),
        Item("fc_shade", "Shade Hunt", icon = "🎨", cat = "QUIZ"),
        Item("fc_seq", "Pattern Run", icon = "📈", cat = "QUIZ"),
        Item("fc_hang", "Hangman", icon = "🪢", cat = "QUIZ"),
        Item("hc_flip", "Gravity Flip", icon = "🔄", cat = "HYPER"),
        Item("hc_plank", "Plank Drop", icon = "🪵", cat = "HYPER"),
        Item("hc_stop", "Vault Cracker", icon = "🔐", cat = "HYPER"),
        Item("hc_bridge", "Stretch Bridge", icon = "🌉", cat = "HYPER"),
        Item("hc_sling", "Sling Shot", icon = "🏹", cat = "HYPER"),
        Item("hc_fill", "Fill Line", icon = "🥛", cat = "HYPER"),
        Item("pz_pipe", "Power Grid", icon = "🚰", cat = "PUZZLE"),
        Item("pz_beam", "Light Bounce", icon = "🔦", cat = "PUZZLE"),
        Item("pz_symm", "Mirror Image", icon = "🪞", cat = "PUZZLE"),
        Item("pz_sokoban", "Box Push", icon = "📦", cat = "PUZZLE"),
        Item("pz_gravity", "Gravity Drop", icon = "⬇️", cat = "PUZZLE"),
        Item("pz_trace", "Trace Route", icon = "🧭", cat = "PUZZLE"),
        Item("pz_sumpair", "Pair Sums", icon = "➕", cat = "PUZZLE"),
        Item("pz_pancake", "Pancake Flip", icon = "🥞", cat = "PUZZLE"),
        Item("pz_bin", "Bit Flip", icon = "🔢", cat = "PUZZLE"),
        Item("pz_roll", "Roll Die", icon = "🎲", cat = "PUZZLE"),
        Item("ar_guard", "Star Guard", icon = "🛸", cat = "ARCADE"),
        Item("ar_turret", "Ring Turret", icon = "🔫", cat = "ARCADE"),
        Item("ar_reflect", "Mirror Shot", icon = "🔦", cat = "ARCADE"),
        Item("ar_brick", "Brick Smash", icon = "🧱", cat = "ARCADE"),
        Item("ar_duel", "Court Duel", icon = "🏓", cat = "ARCADE"),
        Item("ar_ring", "Ring Snake", icon = "🌀", cat = "ARCADE"),
        Item("ar_orbit", "Orbit Dodge", icon = "🪐", cat = "ARCADE"),
        Item("ar_swerve", "Swerve Rush", icon = "🚗", cat = "ARCADE"),
        Item("sim_drive", "Night Highway", icon = "🏎️", cat = "SIMULATION"),
        Item("sim_glide", "Canyon Glider", icon = "🪂", cat = "SIMULATION"),
        Item("sim_roll", "Tilt Board", icon = "🎱", cat = "SIMULATION"),
        Item("sim_tunnel", "Tube Rush", icon = "🌀", cat = "SIMULATION"),
        Item("sim_hpipe", "Halfpipe", icon = "🛹", cat = "SIMULATION"),
        Item("sim_hoops", "Pitch Shot", icon = "🏀", cat = "SIMULATION"),
        Item("sim_range", "Target Range", icon = "🎯", cat = "SIMULATION"),
        Item("sim_dock", "Ferry Dock", icon = "⛴️", cat = "SIMULATION"),
        Item("sim_swing", "Rope Swing", icon = "🪢", cat = "SIMULATION"),
        Item("sim_orbit", "Orbit Hop", icon = "🪐", cat = "SIMULATION"),
        Item("sim_fork", "Warehouse Forklift", icon = "📦", cat = "SIMULATION"),
        Item("sim_crane", "Claw Crane", icon = "🧸", cat = "SIMULATION"),
        Item("st2_slice", "Fruit Slice", icon = "🍉", cat = "STRESS"),
        Item("st2_sorter", "Color Sorter", icon = "🔀", cat = "STRESS"),
        Item("st2_memory", "Card Match", icon = "🎴", cat = "STRESS"),
        Item("st2_pour", "Rain Bucket", icon = "🌧️", cat = "STRESS"),
        Item("st2_tangle", "Untangle", icon = "🧶", cat = "STRESS"),
        Item("st2_odometer", "Odometer", icon = "🔢", cat = "STRESS"),
        Item("st2_zip", "Zipper", icon = "🤐", cat = "STRESS"),
        Item("st2_mix", "Mix Colors", icon = "🎨", cat = "STRESS"),
        Item("sp_penalty", "Penalty Kick", icon = "⚽", cat = "SPORT"),
        Item("sp_bowl", "Lane Bowl", icon = "🎳", cat = "SPORT"),
        Item("sp_skate", "Street Skate", icon = "🛹", cat = "SPORT"),
        Item("sp_juggle", "Keepy Uppy", icon = "🤹", cat = "SPORT"),
        Item("sp_twist", "High Dive", icon = "🤿", cat = "SPORT"),
        Item("wd_anagram", "Unscramble", icon = "🔀", cat = "WORDS"),
        Item("wd_anagram_hard", "Long Unscramble", icon = "🧩", cat = "WORDS"),
        Item("wd_ladder", "Word Ladder", icon = "🪜", cat = "WORDS"),
        Item("wd_cross", "Mini Cross", icon = "🧱", cat = "WORDS"),
        Item("wd_vowel", "Vowel Hunt", icon = "🅰️", cat = "WORDS"),
        Item("wd_wsearch", "Word Search", icon = "🔎", cat = "WORDS"),
        Item("wd_typing", "Type Race", icon = "⌨️", cat = "WORDS"),
        Item("wd_typing_blitz", "Blitz Type", icon = "⏱️", cat = "WORDS"),
        Item("wd_rhyme", "Rhyme Time", icon = "🎵", cat = "WORDS"),
        Item("wd_rhyme_rush", "Rhyme Rush", icon = "🎶", cat = "WORDS"),
        Item("wd_sort", "Sort Words", icon = "🗂️", cat = "WORDS"),
        Item("wd_sort_rush", "Sort Rush", icon = "🏃", cat = "WORDS"),
        Item("wd_emoji", "Emoji Words", icon = "💬", cat = "WORDS"),
        Item("wd_emoji_triple", "Emoji Triple", icon = "🎯", cat = "WORDS"),
        Item("rh_pulse", "Tap Pulse", icon = "💓", cat = "RHYTHM"),
        Item("rh_offbeat", "Off Beat", icon = "🫧", cat = "RHYTHM"),
        Item("rh_piano", "Piano Lanes", icon = "🎹", cat = "RHYTHM"),
        Item("rh_bass", "Bass Walk", icon = "🎸", cat = "RHYTHM"),
        Item("rh_beatmake", "Beat Maker", icon = "🎛️", cat = "RHYTHM"),
        Item("rh_stack", "Beat Stack", icon = "🧱", cat = "RHYTHM"),
        Item("rh_floor", "Dance Floor", icon = "💃", cat = "RHYTHM"),
        Item("rh_spin", "Spin Mark", icon = "💿", cat = "RHYTHM"),
        Item("kd_maze", "Kids Maze", icon = "🌀", cat = "PUZZLE"),
        Item("kd_colour", "Paint Shop", icon = "🖍️", cat = "PUZZLE"),
        Item("kd_bubble", "Bubble Pop", icon = "🫧", cat = "ARCADE"),
        Item("kd_shadow", "Shadow Match", icon = "🐱", cat = "PUZZLE"),
        Item("kd_mirror", "Copy Me", icon = "🪞", cat = "PUZZLE"),
        Item("st3_tear", "Paper Tear", icon = "📜", cat = "STRESS"),
        Item("fc2_capital", "Capital Flash", icon = "🏳️", cat = "QUIZ"),
        Item("fc2_scramble", "Letter Recall", icon = "🔠", cat = "QUIZ"),
        Item("s4_ski", "Slalom Ski", icon = "⛷️", cat = "SIMULATION"),
    )
    private val EXTRA_DESC = mapOf(
        "pong" to "Vertical neon pong: spin, power orbs and an increasingly smart CPU.",
        "flappy" to "Tap to flap: moving pipes, shield, slow-down, perfect pass bonus.",
        "platformer" to "Bounce for gems.",
        "runner" to "Endless desert run: double jump, dive through boulders, dodge vultures.",
        "party" to "Obstacle course.",
        "rps" to "Beat five rivals with their own habits, then go again on a harder tour.",
        "reaction" to "Endless reflex sets with targets and fake-outs; the limit keeps dropping.",
        "shooter" to "Destroy alien waves.",
        "siege" to "Hold the wall wave after wave and pick an upgrade between waves.",
        "missile" to "Homing missiles.",
        "tron" to "Four light riders on one grid; win match after match.",
        "slingshot" to "Endless levels: fling stones, split them mid-air, topple every goblin.",
        "memory" to "Match card pairs.",
        "ttt" to "Beat the AI.",
        "simon" to "Repeat sequence.",
        "numberorder" to "Tap 1–12 in order.",
        "endzone" to "Survive the wasteland day by day: scavenge, build, outlast raids.",
        "basket" to "Score baskets.",
        "darts" to "Play 301 legs with a swaying aim; hold to steady, let go to throw.",
        "space3d" to "Pseudo-3D tunnel.",
        "mancala" to "Sow & capture.",
        "fifteen" to "Slide into order.",
        "boulder" to "Grab diamonds.",
        "hanoi" to "Move the tower.",
        "shutbox" to "Close all numbers.",
        "wordsearch" to "Step on letters.",
        "mathblitz" to "Solve sums to refill the clock; streaks raise the multiplier.",
        "trivia" to "Climb an endless quiz ladder with a 50:50 and a skip.",
        "sandbox" to "Paint falling sand.",
        "duckhunt" to "Endless rounds of birds; three shells a pair, the quota keeps rising.",
        "bomber" to "Crate mazes stage after stage: clear the critters, find the exit.",
        "gravity" to "Flip gravity.",
        "nightswarm" to "Auto-fire survival.",
        "lander" to "Soft landings.",
        "artillery" to "Tank duels on crumbling hills with wind and four kinds of shell.",
        "tinyrts" to "Spawn units.",
        "parking" to "Maneuver in.",
        "airhockey" to "First to 3.",
        "traffic" to "Toggle lights.",
        "atc" to "Clear planes.",
        "plinko" to "Drop into slots.",
        "blackjack" to "Beat the dealer.",
        "stock" to "Buy low sell high.",
        "barista" to "Run a café day after day; new recipes join the menu.",
        "fishing" to "Cast & reel.",
        "burger" to "Stack every order from a swinging crane; perfect drops grow it back.",
        "horse" to "Bet on horses.",
        "p2nono" to "Solve the hidden picture using the number clues. Drag to paint.",
        "p2flow" to "Connect the matching colored dots by dragging.",
        "p2blocks" to "Drag blocks onto the 10x10 grid, fill rows/columns, and clear them.",
        "p2rush" to "Slide the cars and get the red car to the exit.",
        "p2pop" to "Pop the balloons one by one. The easiest way to shake off stress.",
        "p2subway" to "Endless rail run: lanes, train roofs, ramps and jetpacks.",
        "p2word" to "Find the words in the letter grid (with hints).",
        "p3cafe" to "Chain the orders, keep customers happy, grow your cafe.",
        "p3space" to "Buy cheap between planets, sell high, escape pirates, upgrade your ship.",
        "p5_archery" to "Read the wind, aim, and score the target points with 12 arrows.",
        "p5_shootout" to "5 shots + 5 keeper turns: swipe to shoot, tap to save.",
        "p5_boxing" to "Read the opponent's move: dodge, block, combo. 3 opponents.",
        "p5_angler" to "Time it, keep the rhythm, catch the rare fish.",
        "p5_rhythm" to "4-lane rhythm: 3 short songs, keep the accuracy goal.",
        "p5_skate" to "Jump off ramps, flip, slide on rails; reach the point goal.",
        "p5_dungeon" to "Explore the generated dungeon, turn-based battles, collect loot, defeat the dragon.",
        "p1_crossing" to "Cross the road and river, reach 5 homes.",
        "p1_centipede" to "Destroy the neon worm, protect the mushroom field.",
        "p1_bombmaze" to "Break the blocks, destroy the monsters, find the exit.",
        "p1_dig" to "Dig the ground, inflate and burst the monsters, drop the rocks.",
        "p1_lander" to "Use fuel sparingly, land softly on the pads.",
        "p7_stack" to "Drop the sliding block right on top, cut the overhang.",
        "p7_cake" to "Stack the cake layers, a perfect drop grows the layer back.",
        "p7_crane" to "Drop the crate at the right moment from the swinging crane so the tower stays balanced.",
        "p10_tubes" to "Group the colors into the tubes.",
        "p10_birds" to "Gather birds of the same color on the same branch.",
        "p10_balls" to "One ball per move.",
        "p10_crates" to "The bottom crates are hidden, sort them.",
        "p10_potions" to "Tall bottles, hidden colors.",
        "p10_jars" to "Short jars, many colors.",
        "p13_bj_classic" to "Classic 21: beat the dealer, reach 500 chips.",
        "p13_wd5" to "Find the 5-letter word in 6 tries.",
        "p13_wd4" to "4-letter words, 5 tries, faster pace.",
        "p13_wd6" to "Hard 6-8 letter words.",
        "p13_wdanimal" to "Find the hidden animal name. The first letter is a gift.",
        "p13_wdcity" to "Find the hidden city from the 81 provinces.",
        "p13_wdfood" to "Guess the hidden dish from Turkish cuisine.",
        "p13_wdblitz" to "Solve 4 words in 90 seconds, each correct one adds 8 s.",
        "p13_wdduo" to "Solve two words at once with the same guesses.",
        "p13_mil" to "12 questions, 3 jokers: climb the million-dollar ladder.",
        "p13_mil_hist" to "Only history questions, the hard ones are saved for last.",
        "p13_mil_sci" to "Physics, chemistry, biology: rise with science questions.",
        "p13_mil_geo" to "A hard geography race with no jokers.",
        "p13_blitz_all" to "12 seconds per question, 3 lives, get 15 right.",
        "p13_blitz_sport" to "Sports and arts questions, 10 seconds, get 12 right.",
        "p13_riddle" to "Turkish riddles: pick the right answer.",
        "p13_duel" to "Race a bot opponent: first to 10 points wins.",
        "p13_duel_pro" to "A faster, more accurate opponent. Play to 12 points.",
        "st_bubble" to "Tap or drag the balloons.",
        "st_clicky" to "Tap to click for 20 seconds.",
        "st_sand" to "Drag the sand to clear it.",
        "st_dial" to "Turn the dial, release at the right angle.",
        "st_stress" to "Squeeze the ball, the stress bar must not run out.",
        "st_spring" to "Pull the ball back, release, hit the target.",
        "st_jelly" to "Tap a jelly, let the wave spread.",
        "fc_match" to "Pair each picture with its word.",
        "fc_spell" to "Spell the word from its picture.",
        "fc_shade" to "Find the tile with a different shade.",
        "fc_seq" to "Find the next number in the pattern.",
        "fc_hang" to "Guess the letters before the hearts run out.",
        "hc_flip" to "Spikes on both sides. Flip.",
        "hc_plank" to "Endless 3D tower; overhang gets sliced off, perfect drops grow it back.",
        "hc_stop" to "Stop the needle in the notch to crack each lock. Endless vaults.",
        "hc_bridge" to "Hold to grow the pole, land on the red mark, keep the run going.",
        "hc_sling" to "Pull and fling stones to knock every can off the shelves.",
        "hc_fill" to "Hold to pour each drink into the band without spilling.",
        "pz_pipe" to "Rotate the cables until every house lights up.",
        "pz_beam" to "Turn the mirrors to bounce the beam to the sensor.",
        "pz_symm" to "Paint the right half to mirror the left before time runs out.",
        "pz_sokoban" to "Swipe to push every box onto a target.",
        "pz_gravity" to "Swipe to change gravity and drop the ball in.",
        "pz_trace" to "One line through every cell, numbers in order.",
        "pz_sumpair" to "Clear pairs that make the target before the clock runs out.",
        "pz_pancake" to "Flip the stack into order in as few flips as you can.",
        "pz_bin" to "Flip the lamps to make the binary number, beat the clock.",
        "pz_roll" to "Roll the die to the flag with the right face on top.",
        "ar_guard" to "Stop the descending swarm.",
        "ar_turret" to "Hold to aim the core turret, survive the waves, earn upgrades.",
        "ar_reflect" to "Bank the laser off the walls to hit every crystal.",
        "ar_brick" to "Drag the paddle, catch power-ups, smash wall after wall.",
        "ar_duel" to "First to five points.",
        "ar_ring" to "Switch lanes round the ring, eat, grow, dodge the spikes.",
        "ar_orbit" to "Tap to reverse your orbit, grab stars, skim past rocks.",
        "ar_swerve" to "Traffic in five lanes.",
        "sim_drive" to "Steer the neon highway through the curves and overtake the traffic.",
        "sim_glide" to "Hold to climb, let go to dive for speed, thread the rings.",
        "sim_roll" to "Tilt the board to roll the marble, grab every gem, skip the holes.",
        "sim_tunnel" to "Spin the tube to slip through the gap in every ring.",
        "sim_hpipe" to "Pump the ramp, fly off the lip, spin and land it straight.",
        "sim_hoops" to "Flick the ball into a moving hoop; swishes score double.",
        "sim_range" to "Shoot the targets, spare the civilians, swipe to reload.",
        "sim_dock" to "Brake and stop inside the pier slot.",
        "sim_swing" to "Let go at the right moment to grab the next rope over the river.",
        "sim_orbit" to "Launch from planet to planet and get caught by their gravity.",
        "sim_fork" to "Carry pallets onto the green pads.",
        "sim_crane" to "Line up the claw over a plush; off-centre grabs slip.",
        "st2_slice" to "Slice the flying balls by dragging.",
        "st2_sorter" to "Tap left or right to send the ball to the same-colored box.",
        "st2_memory" to "Find the matching shape cards.",
        "st2_pour" to "Drag the bucket and catch the drops.",
        "st2_tangle" to "Drag the knots so the lines don't cross.",
        "st2_odometer" to "Slide the wheels to set the target number.",
        "st2_zip" to "Pull the handle all the way. Let go and it opens.",
        "st2_mix" to "Hold the jumpsuits, mix the color on top.",
        "sp_penalty" to "Swipe to shoot past a keeper who keeps getting better.",
        "sp_bowl" to "Swipe to bowl, curve it to hook, chase strikes.",
        "sp_skate" to "Ollie the cones, grind the rails, kickflip in the air.",
        "sp_juggle" to "Kick the ball up, centre kicks are perfect, grab the stars.",
        "sp_twist" to "Hold to spin, let go to straighten, enter the water head first.",
        "wd_anagram" to "Rebuild the scrambled word.",
        "wd_anagram_hard" to "Longer words, same idea.",
        "wd_ladder" to "Change one letter at a time.",
        "wd_cross" to "Fill the crossing words.",
        "wd_vowel" to "Only vowels are missing.",
        "wd_wsearch" to "Trace the hidden words.",
        "wd_typing" to "Type the word before time runs out.",
        "wd_typing_blitz" to "Half the time.",
        "wd_rhyme" to "Find the word that rhymes.",
        "wd_rhyme_rush" to "Four choices instead of three.",
        "wd_sort" to "Drop each word in its bin.",
        "wd_sort_rush" to "Four bins, a clock on each word.",
        "wd_emoji" to "Guess the word from two emoji.",
        "wd_emoji_triple" to "Three emoji, four choices.",
        "rh_pulse" to "Tap as each ring closes on the beat of a live synth track.",
        "rh_offbeat" to "The drum hits the beat, you clap the off-beats.",
        "rh_piano" to "Tap the keys as they reach the line to play the tune.",
        "rh_bass" to "Play the bass line lane by lane on the beat.",
        "rh_beatmake" to "Place the beats that are missing.",
        "rh_stack" to "Drop each block on the beat or the tower gets thinner.",
        "rh_floor" to "Tap each tile as its frame closes on the beat.",
        "rh_spin" to "Tap as the hand sweeps over each dot on the dial.",
        "kd_maze" to "Step to the star.",
        "kd_colour" to "Paint what your friend asks for, then mix new colours.",
        "kd_bubble" to "Pop the bubbles.",
        "kd_shadow" to "Find the shadow that fits the picture.",
        "kd_mirror" to "Watch the animal pads light up, then play the tune back.",
        "st3_tear" to "Tear the paper along the dotted line. Don't drift off it.",
        "fc2_capital" to "A country flashes. Pick its capital.",
        "fc2_scramble" to "Memorize the word, then rebuild it from shuffled letters.",
        "s4_ski" to "Carve through the gates and dodge the trees as the slope speeds up.",
    )

    /** Every game of the page: the first fifty, then all the others, so the shelf shows the whole collection. */
    // the stress toys live inside Stress Toys, not one by one on the shelf
    // the variants of one game are one entry: its skins are picked when it starts (the page's own list does the same, see "one game per engine")
    private val MERGED = listOf(
        Item("sortit", "Sort It", icon = "🧪", cat = "PUZZLE") to listOf("p10_tubes", "p10_birds", "p10_balls", "p10_crates", "p10_potions", "p10_jars"),
        Item("hillrace", "Hill Race", icon = "🏔️", cat = "RACING") to listOf("p12_hill_car", "p12_hill_bmx", "p12_hill_haul", "p12_hill_tank", "p12_hill_moon", "p12_hill_monster", "p12_hill_ice", "hillclimb"),
        Item("quizzer", "Quiz Show", icon = "❓", cat = "QUIZ") to listOf("p13_mil", "p13_mil_hist", "p13_mil_sci", "p13_mil_geo", "p13_blitz_all", "p13_blitz_sport", "p13_riddle", "p13_duel", "p13_duel_pro"),
        Item("wordhunt", "Word Hunt", icon = "🔤", cat = "WORD") to listOf("p13_wd5", "p13_wd4", "p13_wd6", "p13_wdanimal", "p13_wdcity", "p13_wdfood", "p13_wdblitz", "p13_wdduo"),
        Item("wordmark", "Wordmark", icon = "🅰️", cat = "WORD") to listOf("wd_anagram", "wd_anagram_hard", "wd_ladder", "wd_cross", "wd_vowel", "wd_wsearch", "wd_emoji", "wd_emoji_triple", "wd_rhyme", "wd_rhyme_rush", "wd_sort", "wd_sort_rush", "wd_typing", "wd_typing_blitz", "fc_spell", "fc_hang", "fc_match", "fc2_scramble"),
        Item("braingym", "Brain Gym", icon = "🧠", cat = "QUIZ") to listOf("fc_shade", "fc_seq", "fc2_capital"),
        Item("stacker", "Stacker", icon = "🏗️", cat = "HYPER") to listOf("p7_stack", "p7_cake", "p7_crane"),
        Item("gravflip", "Gravity Flip", icon = "🔁", cat = "ARCADE") to listOf("gravity", "hc_flip"),
        Item("pongs", "Pong", icon = "🏓", cat = "ARCADE") to listOf("pong", "ar_duel"),
        Item("kidsmatch", "Colour & Match", icon = "🎨", cat = "PUZZLE") to listOf("kd_colour", "kd_shadow", "kd_mirror"),
        Item("logicbits", "Logic Bits", icon = "🧩", cat = "PUZZLE") to listOf("pz_bin", "pz_roll", "pz_trace"),
        Item("kitchen", "Kitchen Rush", icon = "🍳", cat = "ARCADE") to listOf("barista", "burger"),
        Item("digpush", "Dig & Push", icon = "💎", cat = "PUZZLE") to listOf("boulder", "sokoban"),
        Item("holdline", "Hold the Line", icon = "🏰", cat = "ACTION") to listOf("siege", "td"),
        Item("tiltfly", "Tilt & Fly", icon = "🌀", cat = "ACTION") to listOf("n16_tilt", "n03_marble_tilt", "n01_thrust_tunnel"),
    )
    private val MERGED_OF: Map<String, Item> = MERGED.flatMap { (m, ids) -> ids.map { it to m } }.toMap()

    /** The games taken out of the collection (asked by the owner): never on the shelf, in search or in the boxshelf, even when the page still knows them. */
    private val DELETED: Set<String> = """
lightsout, rh_stereo, rh_clap, rh_chord, rh_ladder, rh_groove, rh_tempo, ar_jump, ar_gate, ar_twin, rh_drumecho, rh_melody,
drift, battleroyale, tennis, football, dodge, holdline, p2match, n16_twin, breakout, impostor, n14_lampbreaker, n19_convoyguard,
n05_loop, n19_beltminer, n19_gravcourier, n16_shard, n03_cargo_wagon, n14_velvet, n04_pixel_mosaic, colony, n01_rune_slash, watersort, n06_rush, n19_portarb,
n19_warpdash, n04_stroke_beat, n05_bumper, n14_crumble, n04_hue_hunt, kd_catch, n15_swarm, n05_echo, drone, n14_rubble, p1_galaga, homerun,
n04_splat_shot, n03_domino_relay, n05_callresp, n16_bloom, n04_pigment_echo, n09_flashdeck, doodle, n13_gravflip, n17_timing_mint, n19_tickertape, n15_ricochet, n15_prism,
zone, n08_ram, n09_termmatch, n05_tempo, n10_vault, p14_arena_gladiator, p14_arena_orbs, p14_arena_piranha, p14_arena_planet, p14_arena_blob, p14_arena_slime, n13_shaftclimb,
n18_lane_strike, n17_star_rebirth, n07_lurematch, n12_bubblecatch, p14_gates_goldball, p14_gates_cheese, p14_gates_lava, p14_gates_snowball, p14_gates_robot, p14_gates_duck, p14_gates_penguin, p14_gates_horde,
p14_gates_crowd, n10_echo, n12_slicestring, n13_crumble, p14_survivor_pumpkin, p14_survivor_robo, p14_survivor_frost, p14_survivor_hall, p14_survivor_tank, p14_survivor_ants, p14_survivor_eye, p14_survivor_boar,
p14_survivor_bats, p14_survivor_mine, p14_survivor_laser, p14_survivor_shotgun, p14_survivor_blade, p14_survivor_zombie, n09_echo, n09_oddshade, ar_lanes, n08_weave, sim_maze, n12_laneburst,
p14_hop_burglar, p14_hop_mix, p14_hop_ice, p14_hop_pond, p14_hop_chick, p14_hop_bunny, p14_hop_laser, p14_hop_rail, p14_hop_river, p14_hop_cross, p14_timing_brick, p14_timing_pizza,
p14_timing_sashimi, p14_timing_archer, p14_timing_wreck, p14_timing_neon, p14_timing_tower, p14_timing_flip, p14_timing_safe, p14_timing_laser, p14_timing_pour, n17_gearworks, n07_icehole, n06_chop,
sp_rowing, n07_trawldrop, n08_gates, p14_catch_moon, p14_catch_pinata, p14_catch_gem, p14_catch_sushi, p14_catch_pearl, p14_catch_lantern, p14_catch_tea, p14_catch_acorn, p14_catch_snow,
p14_catch_meteor, p14_catch_junk, p14_catch_stars, p14_catch_pizza, p14_catch_magnet, p14_catch_candy, n07_linetension, sim_rail, n08_shift, sim_tower, wd_wsearch_big, fruitcatch,
fc_sort, a5_colorword, p14_tap_popstar, p14_tap_firefly, p14_tap_gem, p14_tap_debris, p14_tap_popcorn, p14_tap_bug, p14_tap_pinata, p14_tap_ghost, p14_tap_balloon, p14_tap_bubble,
a5_ramp, a5_pendulum, s4_cannon, pianotiles, maze, tank, wd_cross_big, s4_heli, higherlower, st3_gears, whack, stack,
hc_swing, hc_ramp, hc_orbit, hc_gaphop, wd_missing, p14_idle_dino, p14_idle_robot, p14_idle_pizza, p14_idle_potion, p14_idle_farm, p14_idle_space, p14_idle_lemon,
p14_idle_gold, st2_domino, mech, blockcraft, rh_sweep, rh_metro, rh_rain, kd_bigsmall, sp_reflex, kd_garden, rh_gap, kd_rainbow,
kd_shapesort, kd_mix, hc_tap, kd_stack, sp_sprint, sp_jumprope, fc_stroop, sp_archery, sp_javelin, sp_hoops, kd_count, ski,
kd_dots, pz_slide, sp_catch, kd_odd, kd_next, fc_odd, sp_curling, kitchen, scramble, fc_memory, delivery, kd_memanimal,
fc_math, ar_wall, kd_pattern, sp_keeper, fc_missing, fc_tf, penalty, frogger, hc_chute, pz_flood, sp_hurdle, ar_vpong,
pz_ring, kd_feed, colorswitch, fc_flash, sp_slalom, kd_paint, roulette, st2_mandala, st_spinner, pz_colorrow, sp_pingpong, sp_puck,
ar_drop, dicepoker, pegsol, hc_match, ar_chimney, pz_lock, life, st_beads, hc_catch, hc_ring, fc_recall, ar_climb,
st2_follow, fc2_numword, st_rhythm, pz_herd, sp_putt, ar_flip, hc_lanes, st_magnet, hc_slice, pz_ops, st_squeeze, pz_parity,
st_toggle, wd_drop, ar_split, fc_digits, pz_nono, wd_drop_fast, st_slime, hangman, wordplay, hc_keepup, sub, mastermind,
hc_zig, st3_breath, wd_ladder_tough, st2_simon, ar_worm, hc_peg
,
kd_maze, pz_beam, rh_beatmake
""".split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val LIST: List<Item> = (CURATED + EXTRA.filter { e -> e.cat != "STRESS" && CURATED.none { it.id == e.id } })
        .filter { it.id !in DELETED }
        // a deleted group (Hold the Line, Kitchen Rush, Word Play) leaves its members as games of their own
        .map { MERGED_OF[it.id]?.takeIf { m -> m.id !in DELETED } ?: it }.filter { it.id !in DELETED }.distinctBy { it.id }
    const val PREFIX = "mega:"

    /** What each game is, in a line: English, Turkish (shown on the game's Details). */
    private val DESC = mapOf(
        "lostpath" to ("A night walk on a lost path: find five memories upstairs in the houses and bring them back to where you woke." to "Kayıp bir patikada gece yürüyüşü: evlerin üst katlarındaki beş anıyı bul, uyandığın yere geri getir."),
        "blade" to ("Sword duels against waves of fighters in a 3D arena." to "Üç boyutlu arenada dalga dalga savaşçılara karşı kılıç düellosu."),
        "nebula" to ("Fly a ship through a nebula: shoot and dodge." to "Bir nebulanın içinde gemi uçur: vur ve kaç."),
        "voxel" to ("Mine and build with blocks in a 3D world." to "Üç boyutlu dünyada blok kazı ve inşa et."),
        "calradia" to ("A medieval war game: lead an army and conquer lands." to "Orta çağ savaş oyunu: ordu yönet, toprak fethet."),
        "drift3d" to ("Race and drift on a neon highway at night." to "Gece neon otobanda yarış ve drift yap."),
        "spellmerge" to ("Merge spells to fight your way through a dungeon." to "Büyüleri birleştirerek zindanda ilerle."),
        "fighter" to ("A 2D fighting game with neon fighters." to "Neon dövüşçülerle 2D dövüş oyunu."),
        "horde" to ("Survive waves of monsters and grow stronger." to "Canavar dalgalarına karşı hayatta kal, güçlen."),
        "bastion" to ("Defend your fortress with towers and units." to "Kuleler ve birliklerle kaleni savun."),
        "dungeon" to ("Explore dungeons, fight and collect loot." to "Zindanları keşfet, savaş, ganimet topla."),
        "2048" to ("Slide and merge tiles until you reach 2048." to "Kareleri kaydırıp birleştir, 2048'e ulaş."),
        "tetris" to ("Endless falling blocks with hold, ghost piece and combos." to "Hold, hayalet parça ve kombolarla bitmeyen blok yağmuru."),
        "sudoku" to ("Fill the 4×4 grid with no repeats." to "4×4 tabloyu tekrarsız doldur."),
        "minesweeper" to ("Open safe cells and avoid the mines." to "Güvenli kareleri aç, mayınlardan kaç."),
        "watersort" to ("Pour water until every tube holds one colour." to "Her tüpte tek renk kalana dek suyu aktar."),
        "sokoban" to ("Push crates onto the marks." to "Kasaları işaretli yerlere it."),
        "checkers" to ("Capture all of the other player's pieces." to "Rakibin tüm taşlarını ye."),
        "othello" to ("Flip the other colour by surrounding it." to "Rakibin rengini kuşatarak çevir."),
        "connect4" to ("Line up four discs before your rival." to "Rakibinden önce dört taşı yan yana getir."),
        "battleship" to ("Guess where the enemy ships are and sink them." to "Düşman gemilerinin yerini tahmin edip batır."),
        "bubble" to ("Pop bubbles in groups, drop whole clusters, the ceiling keeps coming." to "Balonları grup grup patlat, kümeleri düşür, tavan inmeye devam eder."),
        "samegame" to ("Pop groups of same-coloured blocks." to "Aynı renkli blok gruplarını patlat."),
        "pipes" to ("Connect the pipes before the water flows." to "Su akmadan boruları birleştir."),
        "td" to ("Build turrets to stop the waves." to "Dalgaları durdurmak için taret kur."),
        "village" to ("Build a pixel village and keep it fed." to "Piksel köyü kur, halkı doyur."),
        "colony" to ("Build a colony on the moon." to "Ayda koloni kur."),
        "p3empire" to ("An idle empire: build, ascend, collect crowns." to "Boşta imparatorluk: kur, yüksel, taç topla."),
        "p3roads" to ("Draw roads from houses to their targets; do not let traffic jam." to "Evlerden hedeflere yol çiz; trafiğin tıkanmasına izin verme."),
        "idle" to ("Tap and upgrade your business." to "Dokun ve işini geliştir."),
        "p14_idle_cookie" to ("Bake cookies, buy ovens and grow the factory." to "Kurabiye yap, fırın al, fabrikayı büyüt."),
        "farm" to ("Plant, harvest and sell." to "Ek, hasat et, sat."),
        "factory" to ("Move goods through a production line." to "Malları üretim hattından geçir."),
        "blockcraft" to ("Mine blocks and build." to "Blok kaz ve bir şeyler inşa et."),
        "snake" to ("Eat apples and grow without hitting yourself." to "Elma ye, kendine çarpmadan büyü."),
        "breakout" to ("Break the bricks with a bouncing ball." to "Zıplayan topla tuğlaları kır."),
        "pac" to ("Eat every pellet and keep away from the ghosts." to "Tüm topları ye, hayaletlerden kaç."),
        "pinball" to ("Flip the ball, hit bumpers, chase a high score." to "Topu çevir, tamponlara vur, yüksek skorun peşine düş."),
        "doodle" to ("Jump upward from platform to platform." to "Platformdan platforma yukarı zıpla."),
        "hillclimb" to ("Drive up the hills and watch your fuel." to "Tepeleri tırman, yakıta dikkat et."),
        "golf" to ("Putt the ball into the hole in the fewest strokes." to "Topu en az vuruşta deliğe sok."),
        "pool" to ("Pocket your balls in 8-ball pool." to "8 top bilardoda toplarını cebe sok."),
        "bowling" to ("Roll the ball and knock down all the pins." to "Topu yuvarla, tüm lobutları devir."),
        "racing" to ("Race three laps and reach the podium." to "Üç tur yarış, podyuma çık."),
        "drift" to ("Chain drifts for points." to "Drift'leri zincirle, puan topla."),
        "invaders" to ("Shoot the descending rows of aliens." to "İnen uzaylı sıralarını vur."),
        "asteroid" to ("Shoot asteroids and mine them." to "Asteroitleri vur ve kaz."),
        "tank" to ("Fight enemy tanks." to "Düşman tanklarıyla savaş."),
        "p4fps" to ("A fast first-person shooter in a neon arena." to "Neon arenada hızlı birinci şahıs nişancı."),
        "p4marble" to ("Guide a marble through a 3D track." to "Bir bilyeyi 3D parkurdan geçir."),
        "runner3d" to ("Endless 3D metro run with trains, coins, magnets and shields." to "Trenler, altınlar, mıknatıs ve kalkanla bitmeyen 3D metro koşusu."),
    )

    /** What the game is, in the phone's language. */
    fun desc(pkg: String): String = DESC[pkg.removePrefix(PREFIX)]?.let { com.umutk.pulse.tr(it.first, it.second) } ?: EXTRA_DESC[pkg.removePrefix(PREFIX)].orEmpty()

    /** Built-in games taken off the shelf by hand (the shelf's back cover), until they are brought back in the settings. */
    fun removed(c: Context): Set<String> = prefs(c).getStringSet("megaRemoved", emptySet()) ?: emptySet()
    fun remove(c: Context, pkg: String) { prefs(c).edit().putStringSet("megaRemoved", removed(c) + pkg.removePrefix(PREFIX)).apply() }
    fun restore(c: Context, id: String) { prefs(c).edit().putStringSet("megaRemoved", removed(c) - id).apply() }
    fun restoreAll(c: Context) { prefs(c).edit().remove("megaRemoved").apply() }

    /** On the shelf unless switched off in the shelf's settings. */
    fun enabled(c: Context): Boolean = prefs(c).getBoolean("miniGames", true)

    fun isMega(pkg: String) = pkg.startsWith(PREFIX)

    /** The picture inside a game's case and on its disc (assets/megacovers/<id>_in.webp), where a game has one: a second picture, not the cover again. */
    fun inner(c: Context, pkg: String): android.graphics.Bitmap? = if (!isMega(pkg)) null else
        runCatching { c.assets.open("megacovers/${pkg.removePrefix(PREFIX)}_in.webp").use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull()

    /** The picture of a game of the page: its own (assets/megacovers), or for the others one made from its mark and name on a colour, kept in the cache. Null for an unknown id. */
    fun cover(c: Context, id: String): android.graphics.Bitmap? {
        runCatching { c.assets.open("megacovers/$id.webp").use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull()?.let { return it }
        // a frame taken from the game itself (see GameShot), once it has been played or the covers were taken from the games
        GameShot.megaFile(c, id).takeIf { it.isFile }?.let { f -> runCatching { android.graphics.BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() }?.let { return it }
        // drawn each time (a few milliseconds) and not kept on the phone: 330 of these as files took about 50 MB
        val item = LIST.firstOrNull { it.id == id } ?: return null
        return made(item)
    }

    private var assetCovers: Set<String>? = null
    /** True when the game came with a picture of its own (assets/megacovers): it is never replaced by a frame. */
    fun hasOwnCover(c: Context, id: String): Boolean {
        val set = assetCovers ?: (runCatching { c.assets.list("megacovers")?.map { it.substringBeforeLast('.') }?.toSet() }.getOrNull() ?: emptySet()).also { assetCovers = it }
        return id in set
    }

    /** The mini games that have neither a picture of their own nor a frame taken from them yet. */
    fun shootQueue(c: Context): List<String> = LIST.map { it.id }.filter { it != "lostpath" && !hasOwnCover(c, it) && !GameShot.has(c, PREFIX + it) }.filter { it !in removed(c) }

    /** Opens the games one after another for a few seconds each and keeps a busy frame of each as its cover. */
    fun shootAll(c: Context) {
        val q = ArrayList(shootQueue(c)); if (q.isEmpty()) return
        val first = q.removeAt(0)
        runCatching {
            c.startActivity(Intent(c, MegaGameActivity::class.java).putExtra("id", first).putExtra("big", LIST.firstOrNull { it.id == first }?.big == true)
                .putExtra("shoot", true).putStringArrayListExtra("queue", q).apply { if (c !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }

    /** A box drawn for the game (see [CoverArt]): a look for its group, its mark large, its name set in a face of its own. */
    private fun made(item: Item): android.graphics.Bitmap {
        val g = if (item.icon.isEmpty() || item.cat.isEmpty()) CoverArt.guess(item.name + " " + (DESC[item.id]?.first ?: EXTRA_DESC[item.id].orEmpty())) else null
        return CoverArt.draw(480, 720, item.name, item.icon.ifEmpty { g!!.second }, item.cat.ifEmpty { g!!.first }, item.id)
    }

    /** The big 3D games whose name (or a word people search them by) holds [q]: they are listed in the launchers' search. */
    fun searchBig(q: String): List<Item> {
        val t = q.trim().lowercase(); if (t.length < 2) return emptyList()
        val also = mapOf("voxel" to listOf("minecraft", "mine", "craft", "blok", "block", "voxel"), "calradia" to listOf("warband", "bannerlord"), "lostpath" to listOf("forest", "orman"))
        return CURATED.filter { it.big && (it.name.lowercase().contains(t) || also[it.id].orEmpty().any { w -> w.startsWith(t) || t.startsWith(w) }) }
    }

    fun open(c: Context, pkg: String) {
        // an old shortcut of a game that is now a skin of a merged one still starts it (the page finds the skin by its old id)
        val it = LIST.firstOrNull { PREFIX + it.id == pkg } ?: (CURATED + EXTRA).firstOrNull { PREFIX + it.id == pkg } ?: return
        runCatching { c.startActivity(Intent(c, MegaGameActivity::class.java).putExtra("id", it.id).putExtra("big", it.big).apply { if (c !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }) }
    }
}

/** VoxelCraft's script and textures: a pack (downloaded when it is first played), else an older APK's own copy. */
internal object VoxelPack {
    const val ID = "voxelcraft"
    /** The page with all the other games. */ const val GAMES = com.umutk.pulse.extras.store.PackAssets.GAMES
    fun file(c: Context, rel: String, pack: String = ID): java.io.File? {
        if (rel.split('/').any { it == ".." }) return null
        return java.io.File(com.umutk.pulse.extras.store.StoreInstaller.dataDir(c, pack), rel).takeIf { it.isFile }
    }
    /** The pack on the phone is the one this APK expects (an installed pack was never replaced before, so an old voxel.js kept running after an update). */
    fun current(c: Context, pack: String = ID): Boolean {
        val m = com.umutk.pulse.extras.store.HdWalls.fallback(pack) ?: return true
        val v = com.umutk.pulse.extras.store.StoreInstaller.installedVersion(c, m) ?: return true
        return com.umutk.pulse.extras.store.compareVersions(m.surum, v) <= 0
    }
    fun ready(c: Context, pack: String = ID) = file(c, if (pack == ID) "voxel.js" else "mega.html", pack) != null && current(c, pack)
    /** Downloads the pack (or its newer version) unless it is already coming. */
    fun fetch(c: Context, pack: String = ID) {
        val m = com.umutk.pulse.extras.store.HdWalls.fallback(pack) ?: return
        if (com.umutk.pulse.extras.store.StoreInstaller.state(c, m) != com.umutk.pulse.extras.store.ModuleState.DOWNLOADING) com.umutk.pulse.extras.store.StoreInstaller.download(c, m)
    }
}

/** One built-in game, full screen. The page is the whole collection; the chosen game is started in it, and the page's own list is never shown. */
class MegaGameActivity : Activity() {
    private var web: WebView? = null
    private var started = false
    private val host = "mega.pulse.local"
    // "Take covers from the games": the games are opened one after another, each plays itself for a few seconds and a busy frame becomes its cover
    private var shoot = false
    private val queue = ArrayList<String>()
    private var shotTotal = 0
    private var runner: ShotRunner? = null
    private var progress: android.widget.TextView? = null

    /** A file a game asks for (a texture pack, a skin, a world): the phone's own picker, and its answer back to the page. */
    private var picking: android.webkit.ValueCallback<Array<android.net.Uri>>? = null
    private val chooser = object : android.webkit.WebChromeClient() {
        override fun onShowFileChooser(v: WebView?, cb: android.webkit.ValueCallback<Array<android.net.Uri>>?, p: FileChooserParams?): Boolean {
            picking?.onReceiveValue(null); picking = cb
            val image = p?.acceptTypes?.any { it.startsWith("image/") } == true
            val i = Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType(if (image) "image/*" else "*/*")
            return runCatching { @Suppress("DEPRECATION") startActivityForResult(i, 71); true }.getOrElse { picking?.onReceiveValue(null); picking = null; true }
        }
    }
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 71) { picking?.onReceiveValue(data?.data?.takeIf { resultCode == RESULT_OK }?.let { arrayOf(it) }); picking = null }
    }

    inner class Bridge {
        /** A world of VoxelCraft as a zip into Downloads. */
        @JavascriptInterface fun saveFile(name: String, b64: String): Boolean = runCatching {
            val n = name.replace(Regex("[/\\\\:*?\"<>|]"), "").trimStart('.').take(80).let { if (it.endsWith(".zip", true)) it else "$it.zip" }
            val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                val dl = android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI
                val u = contentResolver.insert(dl, android.content.ContentValues().apply { put("_display_name", n); put("mime_type", "application/zip") }) ?: return@runCatching false
                (contentResolver.openOutputStream(u) ?: return@runCatching false).use { it.write(bytes) }
            } else java.io.File(com.umutk.pulse.PulseDirs.sub("Games").also { it.mkdirs() }, n).writeBytes(bytes)
            true
        }.getOrDefault(false)
        /** The page went back to its own list (the game was left): this window closes, the shelf is under it. */
        @JavascriptInterface fun hubShown() { runOnUiThread { if (started && !shoot) { web?.alpha = 0f; finish() } } }
        /** The started game has drawn its first frames: the opening goes once that picture is on the screen. */
        @JavascriptInterface fun painted() { runOnUiThread { reveal() } }
        /** A game that is a pack of its own (VoxelCraft) is not on the phone yet: asked once, downloaded, then the page starts it. */
        @JavascriptInterface fun needPack(id: String) { if (id == VoxelPack.ID) runOnUiThread { askVoxel() } }
        @JavascriptInterface fun vibrate(ms: Int) {
            runCatching {
                val v = getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                val d = ms.coerceIn(1, 2000).toLong()
                if (android.os.Build.VERSION.SDK_INT >= 26) v.vibrate(android.os.VibrationEffect.createOneShot(d, android.os.VibrationEffect.DEFAULT_AMPLITUDE)) else @Suppress("DEPRECATION") v.vibrate(d)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val id = intent.getStringExtra("id") ?: run { finish(); return }
        val big = intent.getBooleanExtra("big", false)
        shoot = intent.getBooleanExtra("shoot", false)
        intent.getStringArrayListExtra("queue")?.let { queue.addAll(it) }
        shotTotal = queue.size + 1
        val w = WebView(this)
        web = w
        w.setBackgroundColor(Color.BLACK)
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        w.settings.mediaPlaybackRequiresUserGesture = false
        w.settings.textZoom = 100
        w.settings.allowFileAccess = false
        w.isLongClickable = false
        w.setOnLongClickListener { true }
        w.addJavascriptInterface(Bridge(), "AndroidBridge")
        w.addJavascriptInterface(GameSaves.Bridge(this, GameSaves.MEGA), "PulseSave")
        w.webChromeClient = chooser
        // Lost Path is a page of its own: its ambience is White Noise's loops (fetched in the background when they are not on the phone yet)
        val lost = id == "lostpath"
        if (lost && com.umutk.pulse.extras.whitenoise.ambientMissing(this)) Thread { runCatching { com.umutk.pulse.extras.whitenoise.fetchAmbient(applicationContext) } }.start()
        w.webViewClient = object : WebViewClient() {
            // the page and three.js come from the app itself, under a name of their own (so the games keep their saves between starts)
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val u = request.url
                if (u.host != host) return null
                val name = u.lastPathSegment ?: return null
                val nf = WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), java.io.ByteArrayInputStream(ByteArray(0)))
                if (lost) {
                    val path = u.path.orEmpty()
                    return when {
                        path == "/lostpath/index.html" -> runCatching { WebResourceResponse("text/html", "utf-8", java.io.ByteArrayInputStream(GameSaves.inject(assets.open("lostpath/index.html").use { it.readBytes() }))) }.getOrNull()
                        name == "three.min.js" -> runCatching { WebResourceResponse("application/javascript", "utf-8", assets.open("mega/three.min.js")) }.getOrNull()
                        path.startsWith("/lostpath/amb/") && name.matches(Regex("[a-z_]+\\.ogg")) -> java.io.File(filesDir, "extras/bundled/ambient/$name").takeIf { it.isFile && it.length() > 0 }
                            ?.let { WebResourceResponse("audio/ogg", null, java.io.FileInputStream(it)) } ?: nf
                        else -> nf
                    }
                }
                // the textures next to the page (terrain, terrain2, terrain3, items, gui/, env/, mobs/; names may hold digits): VoxelCraft's hotbar, hearts, sky and creatures were missing when only terrain.png came through
                // they and VoxelCraft's script live in its pack now (the APK is lighter); an older APK's own copy is still read
                val path = u.path.orEmpty().trimStart('/')
                if (path == "voxel/voxel.js") return if (!VoxelPack.current(this@MegaGameActivity)) nf else VoxelPack.file(this@MegaGameActivity, "voxel.js")?.let { WebResourceResponse("application/javascript", "utf-8", java.io.FileInputStream(it)) } ?: nf
                // the editable biomes file next to the engine (extra world variety); may be absent in an older pack — the page copes
                if (path == "voxel/biomes.js") return VoxelPack.file(this@MegaGameActivity, "biomes.js")?.let { WebResourceResponse("application/javascript", "utf-8", java.io.FileInputStream(it)) } ?: nf
                if (name.endsWith(".png") && !path.contains("..") && path.matches(Regex("[a-z0-9_]+(/[a-z0-9_]+)?\\.png")))
                    return VoxelPack.file(this@MegaGameActivity, path)?.let { WebResourceResponse("image/png", null, java.io.FileInputStream(it)) }
                        ?: runCatching { WebResourceResponse("image/png", null, assets.open("mega/$path")) }.getOrNull() ?: nf
                if (name != "mega.html" && name != "three.min.js") return nf
                return runCatching { if (name.endsWith(".js")) WebResourceResponse("application/javascript", "utf-8", assets.open("mega/$name")) else WebResourceResponse("text/html", "utf-8", java.io.ByteArrayInputStream(GameSaves.inject(com.umutk.pulse.extras.store.PackAssets.open(this@MegaGameActivity, VoxelPack.GAMES, name).use { it.readBytes() }))) }.getOrNull()
            }
            override fun onPageFinished(view: WebView, url: String?) {
                if (lost) { started = true; reveal() }
                else {
                    // the page's own list (the hub) is never drawn in this window: it showed for a moment before the game, and again when a game was left
                    w.evaluateJavascript("(function(){var s=document.createElement('style');s.textContent='#hubScreen{visibility:hidden!important}';document.head.appendChild(s)})()", null)
                    launch(id, big, 0)
                }
            }
        }
        // the game's own opening, like YTXTube's: its picture and a filling line cover the page until the game has drawn itself
        val root = android.widget.FrameLayout(this)
        root.addView(w, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        // (not in the run that takes the covers: its frames are of the game alone)
        if (!shoot) {
            val pic = if (lost) null else runCatching { MegaGames.cover(this, id) }.getOrNull()
            val oc = OpeningView(this, pic)
            cover = oc
            root.addView(oc, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        // a page that never says it has drawn (an old pack) is shown after a few seconds anyway
        root.postDelayed({ if (!isFinishing) reveal() }, 5000)
        setContentView(root, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (shoot) {
            // how far the run is, at the foot of the screen (outside the part of the frame that becomes the cover)
            val t = android.widget.TextView(this).apply {
                setTextColor(Color.WHITE); textSize = 13f; setPadding(24, 10, 24, 10)
                background = android.graphics.drawable.GradientDrawable().apply { cornerRadius = 40f; setColor(0xAA000000.toInt()) }
            }
            addContentView(t, android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL).apply { bottomMargin = 36 })
            progress = t; showProgress()
        }
        immersive()
        // the page of the games is not in the APK: the first game waits for it once
        val page = if (lost) "https://$host/lostpath/index.html" else "https://$host/mega.html"
        if (lost || VoxelPack.ready(this, VoxelPack.GAMES)) w.loadUrl(page) else fetchPack(VoxelPack.GAMES, com.umutk.pulse.tr("Games", "Oyunlar")) { w.loadUrl(page) }
    }

    /** Starts the game once the page has its games ready (asked again a few times while it loads). */
    private fun launch(id: String, big: Boolean, n: Int) {
        val w = web ?: return
        if (started) return
        if (n > 60) { if (shoot) next(); return }
        val q = JSONObject.quote(id)
        val js = "(function(){try{if(typeof MINIS==='undefined'||typeof launchAAA!=='function')return 'wait';" +
            (if (big) "launchAAA($q);" else "var g=MINIS.find(function(m){return m.id===$q})||(window.MINI_OLD&&MINI_OLD[$q]);if(!g)return 'none';hubOpen(g);") + "return 'ok'}catch(e){return 'err'}})()"
        w.evaluateJavascript(js) { r ->
            when {
                r != null && r.contains("ok") -> {
                    started = true
                    // two frames of the game, then the opening goes (the hub's last picture could still be on the screen for one frame)
                    w.evaluateJavascript("requestAnimationFrame(function(){requestAnimationFrame(function(){try{AndroidBridge.painted()}catch(e){}})})", null)
                    w.postDelayed({ watch(id) }, 80)
                }
                r != null && r.contains("wait") -> w.postDelayed({ launch(id, big, n + 1) }, 150)
                else -> if (shoot) next() else finish()
            }
        }
    }

    /** Frames of the running game are taken for its cover: by itself in the run of covers, else while it is played (a game with a picture of its own keeps it). */
    private fun watch(id: String) {
        val w = web ?: return
        runner?.stop(save = true); runner = null
        if (!shoot && MegaGames.hasOwnCover(this, id)) return
        val js = "(function(){try{var h=document.getElementById('hubScreen');return (h&&!h.classList.contains('hidden'))?'hub':'game'}catch(e){return 'game'}})()"
        runner = ShotRunner(this, w, MegaGames.PREFIX + id, shoot, { cb -> w.evaluateJavascript(js) { r -> cb(r?.contains("game") == true) } }, { if (shoot) next() }).also { it.start() }
    }

    /** The next game of the run of covers, or the end of it. */
    private fun next() {
        val w = web ?: return
        runner = null
        if (queue.isEmpty() || isFinishing) { finish(); return }
        val id = queue.removeAt(0)
        showProgress()
        started = false
        w.evaluateJavascript("try{if(typeof goHub==='function')goHub()}catch(e){}", null)
        w.postDelayed({ if (!isFinishing) launch(id, MegaGames.LIST.firstOrNull { it.id == id }?.big == true, 0) }, 450)
    }

    private fun showProgress() { progress?.text = com.umutk.pulse.tr("Covers ${shotTotal - queue.size} / $shotTotal", "Kapaklar ${shotTotal - queue.size} / $shotTotal") }

    private var cover: OpeningView? = null

    /** The opening cover goes once the web page's picture of the game is really on the screen. */
    private fun reveal() {
        val oc = cover ?: return
        cover = null
        val w = web
        if (w != null && android.os.Build.VERSION.SDK_INT >= 23) w.postVisualStateCallback(1L, object : WebView.VisualStateCallback() { override fun onComplete(requestId: Long) { oc.finish() } })
        else oc.finish()
    }

    /** VoxelCraft is not downloaded yet: it is fetched at once, with no question; a quiet AMOLED screen (black, one thin bar) stands over the game until it is in, then the game starts. */
    private fun askVoxel() { if (!isFinishing) fetchPack(VoxelPack.ID, "VoxelCraft") {
        // the page starts the game itself; a page that has no hook for it is loaded again, so it never waits on a pack that is already in
        web?.evaluateJavascript("(function(){try{if(window.__voxelReady){window.__voxelReady();return 'y'}}catch(e){}return 'n'})()") { r -> if (r?.contains("y") != true) web?.reload() } } }

    private var voxelCover: android.view.View? = null

    private fun fetchPack(pack: String, title: String, then: () -> Unit) {
        if (voxelCover != null) return
        val dp = resources.displayMetrics.density
        val accent = Color.parseColor("#8AB4F8")
        val box = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            isClickable = true
        }
        box.addView(android.widget.TextView(this).apply {
            text = title; setTextColor(Color.WHITE); textSize = 20f
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            gravity = android.view.Gravity.CENTER
        })
        val bar = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            indeterminateTintList = android.content.res.ColorStateList.valueOf(accent)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1F1F1F"))
        }
        box.addView(bar, android.widget.LinearLayout.LayoutParams((180 * dp).toInt(), (4 * dp).toInt()).apply { topMargin = (18 * dp).toInt() })
        val sub = android.widget.TextView(this).apply {
            text = com.umutk.pulse.tr("Downloading…", "İndiriliyor…"); setTextColor(Color.parseColor("#9AA0A6")); textSize = 13f
            gravity = android.view.Gravity.CENTER
        }
        box.addView(sub, android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = (12 * dp).toInt() })
        box.alpha = 0f
        addContentView(box, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        box.animate().alpha(1f).setDuration(150).start()
        voxelCover = box
        val close = { (box.parent as? ViewGroup)?.removeView(box); voxelCover = null }
        val retry = android.widget.TextView(this).apply {
            text = com.umutk.pulse.tr("Try again", "Tekrar dene"); setTextColor(accent); textSize = 14f
            gravity = android.view.Gravity.CENTER; visibility = android.view.View.GONE
            setPadding((20 * dp).toInt(), (10 * dp).toInt(), (20 * dp).toInt(), (10 * dp).toInt())
        }
        box.addView(retry, android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = (14 * dp).toInt() })
        val m = com.umutk.pulse.extras.store.HdWalls.fallback(pack)
        // a stale error from an earlier try is cleared, so the first look is a fresh download
        com.umutk.pulse.extras.store.StoreInstaller.errors.update { it - pack }
        VoxelPack.fetch(this, pack)
        val h = android.os.Handler(android.os.Looper.getMainLooper())
        var n = 0
        var lastPct = -1f
        var still = 0
        var tries = 1
        retry.setOnClickListener {
            retry.visibility = android.view.View.GONE; bar.visibility = android.view.View.VISIBLE
            sub.text = com.umutk.pulse.tr("Downloading…", "İndiriliyor…"); n = 0; still = 0; tries = 1
            com.umutk.pulse.extras.store.StoreInstaller.errors.update { it - pack }
            VoxelPack.fetch(this, pack)
        }
        val tick = object : Runnable {
            override fun run() {
                if (isFinishing) return
                if (VoxelPack.ready(this@MegaGameActivity, pack)) {
                    then()
                    box.animate().alpha(0f).setDuration(200).withEndAction { close() }.start(); return
                }
                val pct = com.umutk.pulse.extras.store.StoreInstaller.progress.value[pack]
                val err = com.umutk.pulse.extras.store.StoreInstaller.errors.value[pack]
                when {
                    pct != null -> {
                        sub.text = com.umutk.pulse.tr("Downloading…", "İndiriliyor…") + " ${(pct * 100).toInt()}%"
                        bar.isIndeterminate = pct <= 0f
                        if (pct > 0f) { bar.max = 1000; bar.progress = (pct * 1000).toInt() }
                        // a transfer that stands still for 40 s is stopped and started again (twice), then the error shows
                        if (pct == lastPct) still++ else { still = 0; lastPct = pct }
                        if (still > 80) {
                            still = 0
                            com.umutk.pulse.extras.store.StoreInstaller.cancel(pack)
                            if (tries < 3) { tries++; h.postDelayed({ VoxelPack.fetch(this@MegaGameActivity, pack) }, 600) }
                            else { bar.visibility = android.view.View.INVISIBLE; sub.text = com.umutk.pulse.tr("The download stopped", "İndirme durdu"); retry.visibility = android.view.View.VISIBLE }
                        }
                    }
                    err != null -> {
                        // a failed try is made once more by itself, then the reason and a button show (it no longer looked like a download forever)
                        if (tries < 2) { tries++; com.umutk.pulse.extras.store.StoreInstaller.errors.update { it - pack }; VoxelPack.fetch(this@MegaGameActivity, pack) }
                        else if (retry.visibility != android.view.View.VISIBLE) { bar.visibility = android.view.View.INVISIBLE; sub.text = err; retry.visibility = android.view.View.VISIBLE }
                    }
                    // nothing running and not in: it is started (a try that ended without a word)
                    m != null && retry.visibility != android.view.View.VISIBLE && n % 6 == 5 -> if (tries < 4) { tries++; VoxelPack.fetch(this@MegaGameActivity, pack) } else { bar.visibility = android.view.View.INVISIBLE; sub.text = com.umutk.pulse.tr("Could not download", "İndirilemedi"); retry.visibility = android.view.View.VISIBLE }
                }
                // three minutes without it (no connection): said, and the window closes
                if (retry.visibility != android.view.View.VISIBLE && ++n > 360) { close(); android.widget.Toast.makeText(this@MegaGameActivity, com.umutk.pulse.tr("No connection", "Bağlantı yok"), android.widget.Toast.LENGTH_SHORT).show(); finish(); return }
                h.postDelayed(this, 500)
            }
        }
        h.postDelayed(tick, 500)
    }

    private fun immersive() {
        runCatching {
            val c = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
            c.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) immersive() }
    override fun onPause() { super.onPause(); web?.onPause() }
    override fun onResume() { super.onResume(); web?.onResume() }
    override fun onDestroy() { runner?.stop(save = true); runner = null; web?.let { (it.parent as? ViewGroup)?.removeView(it); it.destroy() }; web = null; super.onDestroy() }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (shoot) { finish(); return }
        // Back leaves the game (the page closes it, which closes this window); when the page does not answer the window closes itself
        val w = web ?: run { finish(); return }
        // Lost Path: Back closes its settings or map first
        if (intent.getStringExtra("id") == "lostpath") { w.evaluateJavascript("(function(){try{return window.__back&&window.__back()?'y':'n'}catch(e){return 'n'}})()") { r -> if (r?.contains("y") != true) finish() }; return }
        // the page is hidden first, so its list does not show while the game is closed
        w.alpha = 0f
        w.evaluateJavascript("(function(){try{var h=document.getElementById('hubScreen');if(h&&h.classList.contains('hidden')&&typeof goHub==='function'){goHub();return 'back'}}catch(e){}return 'none'})()") { finish() }
    }
}

/**
 * A game's opening, like YTXTube's: its picture over a thin line that fills (blue over grey) on black, over the page while the
 * game gets ready under it; [finish] fills the line and fades it away.
 */
private class OpeningView(c: Context, private val pic: android.graphics.Bitmap?) : android.view.View(c) {
    private val d = c.resources.displayMetrics.density
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
    private var fill = 0f
    private var leaving = false
    // only when it is needed: for the first moment the cover is plain black, and the picture and line show only when the game is slow to draw
    private var shown = false
    private val grow = android.animation.ValueAnimator.ofFloat(0f, .86f).apply {
        duration = 560
        interpolator = android.view.animation.PathInterpolator(.3f, .1f, .25f, 1f)
        addUpdateListener { fill = it.animatedValue as Float; invalidate() }
    }
    private val showRun = Runnable { if (!leaving) { shown = true; grow.start(); invalidate() } }

    init { setBackgroundColor(Color.BLACK); isClickable = true; postDelayed(showRun, 450) }

    fun finish() {
        if (leaving) return
        leaving = true
        removeCallbacks(showRun)
        // the game was quick: the black cover just goes, with no opening at all
        if (!shown) { animate().alpha(0f).setDuration(120).withEndAction { (parent as? ViewGroup)?.removeView(this@OpeningView) }.start(); return }
        // the line ends its first fill, then closes, then the cover fades
        val wait = (grow.duration - grow.currentPlayTime).coerceAtLeast(0L)
        postDelayed({
            grow.cancel()
            android.animation.ValueAnimator.ofFloat(fill, 1f).apply {
                duration = 140
                addUpdateListener { fill = it.animatedValue as Float; invalidate() }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(a: android.animation.Animator) {
                        animate().alpha(0f).setDuration(260).setInterpolator(android.view.animation.DecelerateInterpolator())
                            .withEndAction { (parent as? ViewGroup)?.removeView(this@OpeningView) }.start()
                    }
                })
                start()
            }
        }, wait)
    }

    override fun onDetachedFromWindow() { grow.cancel(); removeCallbacks(showRun); super.onDetachedFromWindow() }

    override fun onDraw(cv: android.graphics.Canvas) {
        if (!shown) return
        val cx = width / 2f; val cy = height / 2f
        val lw = 150 * d; val lh = 3 * d
        var top = cy
        pic?.let { b ->
            // the game's box picture, small and with rounded corners, above the line
            val h = 140 * d; val w = h * b.width / b.height.coerceAtLeast(1)
            val r = android.graphics.RectF(cx - w / 2, cy - h / 2 - 20 * d, cx + w / 2, cy + h / 2 - 20 * d)
            val save = cv.save()
            cv.clipPath(android.graphics.Path().apply { addRoundRect(r, 10 * d, 10 * d, android.graphics.Path.Direction.CW) })
            cv.drawBitmap(b, null, r, paint)
            cv.restoreToCount(save)
            top = r.bottom + 26 * d
        }
        val x0 = cx - lw / 2
        paint.color = Color.parseColor("#3A3A3A")
        cv.drawRoundRect(x0, top, x0 + lw, top + lh, lh / 2, lh / 2, paint)
        paint.color = Color.parseColor("#8AB4F8")
        cv.drawRoundRect(x0, top, x0 + lw * fill, top + lh, lh / 2, lh / 2, paint)
    }
}
