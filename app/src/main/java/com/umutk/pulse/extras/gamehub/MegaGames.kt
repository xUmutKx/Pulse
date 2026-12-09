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
        Item("2048", "2048 Neon"), Item("tetris", "Tetris"), Item("sudoku", "Sudoku Mini"), Item("minesweeper", "Minesweeper"), Item("watersort", "Water Sort"), Item("sokoban", "Sokoban"),
        Item("checkers", "Checkers"), Item("othello", "Othello"), Item("connect4", "Connect 4"), Item("battleship", "Battleship"), Item("bubble", "Bubble Shooter"), Item("samegame", "Same Game"),
        Item("pipes", "Pipe Mania"), Item("td", "Turret Defense"), Item("village", "Pixel Village"), Item("colony", "Moon Colony"), Item("p3empire", "Empire"), Item("p3roads", "Road City"),
        Item("idle", "Idle Tycoon"), Item("p14_idle_cookie", "Cookie Factory"), Item("farm", "Cyber Farm"), Item("factory", "Factory Line"), Item("blockcraft", "Block Miner"),
        Item("snake", "Cyber Snake"), Item("breakout", "Neon Breakout"), Item("pac", "Pellet Chase"), Item("pinball", "Neon Pinball"), Item("doodle", "Doodle Jump"), Item("hillclimb", "Hill Climb"),
        Item("golf", "Mini Golf"), Item("pool", "8-Ball Pool"), Item("bowling", "Strike Bowling"), Item("racing", "Turbo Racer"), Item("drift", "Neon Drift"), Item("invaders", "Space Invaders"),
        Item("asteroid", "Asteroid Miner"), Item("tank", "Tank Blitz"), Item("p4fps", "Neon Arena FPS"), Item("p4marble", "Marble Run 3D"), Item("runner3d", "3D Metro Dash"),
    )
    /** The rest of the games of the page (every mini game of Mega Games that was not picked first): the name, the picture mark and the group the page gives each. */
    private val EXTRA = listOf(
        Item("pong", "Retro Pong", icon = "🏓", cat = "ARCADE"),
        Item("flappy", "Cyber Bird", icon = "🐤", cat = "ARCADE"),
        Item("stack", "Tower Stacker", icon = "🏗️", cat = "ARCADE"),
        Item("maze", "Neon Maze", icon = "🌀", cat = "ARCADE"),
        Item("platformer", "Cloud Platformer", icon = "🪜", cat = "ARCADE"),
        Item("runner", "Canyon Runner", icon = "🏜️", cat = "ARCADE"),
        Item("party", "Fall Dash", icon = "👑", cat = "ARCADE"),
        Item("higherlower", "Higher or Lower", icon = "🃏", cat = "ARCADE"),
        Item("rps", "Rock Paper Scissors", icon = "✂️", cat = "ARCADE"),
        Item("reaction", "Reaction Test", icon = "⚡", cat = "ARCADE"),
        Item("whack", "Whack-a-Mole", icon = "🔨", cat = "ARCADE"),
        Item("fruitcatch", "Fruit Catch", icon = "🍎", cat = "ARCADE"),
        Item("pianotiles", "Piano Tiles", icon = "🎹", cat = "ARCADE"),
        Item("dodge", "Meteor Dodge", icon = "☄️", cat = "ACTION"),
        Item("shooter", "Space Defender", icon = "🚀", cat = "ACTION"),
        Item("mech", "Mech Arena", icon = "🤖", cat = "ACTION"),
        Item("siege", "Castle Defense", icon = "🏰", cat = "ACTION"),
        Item("battleroyale", "Pixel Royale", icon = "🪂", cat = "ACTION"),
        Item("drone", "Sky Drone Strike", icon = "🛸", cat = "ACTION"),
        Item("zone", "Shrinking Zone", icon = "🎯", cat = "ACTION"),
        Item("missile", "Missile Command", icon = "🚀", cat = "ACTION"),
        Item("tron", "Tron Lightcycles", icon = "🏍️", cat = "ACTION"),
        Item("slingshot", "Sling Assault", icon = "🏹", cat = "ACTION"),
        Item("memory", "Memory Match", icon = "🃏", cat = "PUZZLE"),
        Item("ttt", "Tic-Tac-Toe AI", icon = "❌", cat = "PUZZLE"),
        Item("simon", "Simon Says", icon = "🎛️", cat = "PUZZLE"),
        Item("numberorder", "Number Order", icon = "1️⃣", cat = "PUZZLE"),
        Item("lightsout", "Lights Out", icon = "💡", cat = "PUZZLE"),
        Item("hangman", "Hangman", icon = "🔤", cat = "PUZZLE"),
        Item("endzone", "Wasteland", icon = "☢️", cat = "STRATEGY"),
        Item("basket", "Hoop Master", icon = "🏀", cat = "SPORTS"),
        Item("football", "Pixel Soccer", icon = "⚽", cat = "SPORTS"),
        Item("tennis", "Grand Tennis", icon = "🎾", cat = "SPORTS"),
        Item("darts", "Dart Master", icon = "🎯", cat = "SPORTS"),
        Item("impostor", "Crew Suspect", icon = "👾", cat = "RPG"),
        Item("space3d", "3D Warp Tunnel", icon = "🌌", cat = "3D"),
        Item("mancala", "Mancala", icon = "🕳️", cat = "PUZZLE"),
        Item("mastermind", "Code Breaker", icon = "🧠", cat = "PUZZLE"),
        Item("fifteen", "15 Puzzle", icon = "🔳", cat = "PUZZLE"),
        Item("boulder", "Boulder Dash", icon = "💎", cat = "PUZZLE"),
        Item("hanoi", "Tower of Hanoi", icon = "🗼", cat = "PUZZLE"),
        Item("pegsol", "Peg Solitaire", icon = "⚪", cat = "PUZZLE"),
        Item("shutbox", "Shut the Box", icon = "🎲", cat = "PUZZLE"),
        Item("dicepoker", "Dice Poker", icon = "🎲", cat = "PUZZLE"),
        Item("wordsearch", "Word Search", icon = "🔍", cat = "PUZZLE"),
        Item("scramble", "Word Scramble", icon = "🔤", cat = "PUZZLE"),
        Item("mathblitz", "Math Blitz", icon = "➗", cat = "PUZZLE"),
        Item("trivia", "Trivia Rush", icon = "💡", cat = "PUZZLE"),
        Item("life", "Conway Life", icon = "🦠", cat = "PUZZLE"),
        Item("sandbox", "Sandbox", icon = "⏳", cat = "PUZZLE"),
        Item("duckhunt", "Duck Hunt", icon = "🦆", cat = "ARCADE"),
        Item("frogger", "Frogger", icon = "🐸", cat = "ARCADE"),
        Item("bomber", "Bomber Maze", icon = "💣", cat = "ARCADE"),
        Item("colorswitch", "Color Switch", icon = "🎨", cat = "ARCADE"),
        Item("gravity", "Gravity Flip", icon = "🪐", cat = "ARCADE"),
        Item("nightswarm", "Night Swarm", icon = "🧛", cat = "ACTION"),
        Item("lander", "Lunar Lander", icon = "🌙", cat = "ARCADE"),
        Item("artillery", "Artillery Duel", icon = "💥", cat = "ACTION"),
        Item("tinyrts", "Tiny RTS", icon = "🏴", cat = "ACTION"),
        Item("parking", "Parking Master", icon = "🅿️", cat = "ARCADE"),
        Item("delivery", "Delivery Dash", icon = "📦", cat = "ARCADE"),
        Item("sub", "Sub Hunter", icon = "🚤", cat = "ARCADE"),
        Item("penalty", "Penalty Shootout", icon = "⚽", cat = "SPORTS"),
        Item("airhockey", "Air Hockey", icon = "🏒", cat = "SPORTS"),
        Item("homerun", "Homerun Derby", icon = "⚾", cat = "SPORTS"),
        Item("traffic", "Traffic Control", icon = "🚦", cat = "ARCADE"),
        Item("atc", "Air Traffic", icon = "🛫", cat = "ARCADE"),
        Item("plinko", "Plinko", icon = "🎯", cat = "ARCADE"),
        Item("roulette", "Roulette", icon = "🎡", cat = "ARCADE"),
        Item("blackjack", "Blackjack", icon = "🃏", cat = "ARCADE"),
        Item("stock", "Stock Trader", icon = "📈", cat = "ARCADE"),
        Item("barista", "Barista Rush", icon = "☕", cat = "ARCADE"),
        Item("fishing", "Fishing", icon = "🎣", cat = "ARCADE"),
        Item("ski", "Ski Slalom", icon = "⛷️", cat = "SPORTS"),
        Item("burger", "Burger Chef", icon = "🍔", cat = "ARCADE"),
        Item("horse", "Horse Race", icon = "🐎", cat = "SPORTS"),
        // the rest of the page (every game of its list that was not above), with the mark, the group and the line the page gives it
        Item("p2nono", "Nonogram", icon = "🔲", cat = "PUZZLE"),
        Item("p2flow", "Flow Connect", icon = "🌈", cat = "PUZZLE"),
        Item("p2blocks", "Block Blast", icon = "🧱", cat = "PUZZLE"),
        Item("p2match", "Gem Match 3", icon = "💎", cat = "PUZZLE"),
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
        Item("p1_galaga", "Star Formation", icon = "👾", cat = "ACTION"),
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
        Item("st_squeeze", "Squeeze Ball", icon = "🔴", cat = "STRESS"),
        Item("st_spinner", "Fidget Spinner", icon = "🌀", cat = "STRESS"),
        Item("st_slime", "Slime Pull", icon = "🟢", cat = "STRESS"),
        Item("st_clicky", "Click Pen", icon = "🖊️", cat = "STRESS"),
        Item("st_toggle", "Switch Sequence", icon = "🎚️", cat = "STRESS"),
        Item("st_sand", "Kinetic Sand", icon = "⏳", cat = "STRESS"),
        Item("st_beads", "Worry Beads", icon = "📿", cat = "STRESS"),
        Item("st_magnet", "Magnet Dust", icon = "🧲", cat = "STRESS"),
        Item("st_dial", "Lock Dial", icon = "🔐", cat = "STRESS"),
        Item("st_stress", "Stress Ball", icon = "💗", cat = "STRESS"),
        Item("st_spring", "Spring Ball", icon = "⚽", cat = "STRESS"),
        Item("st_rhythm", "Rhythm Squeeze", icon = "🎵", cat = "STRESS"),
        Item("st_jelly", "Jelly Wave", icon = "🍮", cat = "STRESS"),
        Item("fc_memory", "Memory Pairs", icon = "🃏", cat = "QUIZ"),
        Item("fc_match", "Word Match", icon = "🔗", cat = "QUIZ"),
        Item("fc_tf", "True or False", icon = "✔️", cat = "QUIZ"),
        Item("fc_recall", "Tile Echo", icon = "🎯", cat = "QUIZ"),
        Item("fc_spell", "Spell It", icon = "🔤", cat = "QUIZ"),
        Item("fc_digits", "Number Echo", icon = "🔢", cat = "QUIZ"),
        Item("fc_stroop", "Ink Check", icon = "🖍️", cat = "QUIZ"),
        Item("fc_flash", "Flash Cards", icon = "📇", cat = "QUIZ"),
        Item("fc_odd", "Odd One Out", icon = "🔍", cat = "QUIZ"),
        Item("fc_math", "Quick Sum", icon = "➕", cat = "QUIZ"),
        Item("fc_shade", "Shade Hunt", icon = "🎨", cat = "QUIZ"),
        Item("fc_seq", "Pattern Run", icon = "📈", cat = "QUIZ"),
        Item("fc_missing", "Where Was It", icon = "📍", cat = "QUIZ"),
        Item("fc_hang", "Hangman", icon = "🪢", cat = "QUIZ"),
        Item("fc_sort", "Sort It", icon = "🗂️", cat = "QUIZ"),
        Item("hc_flip", "Gravity Flip", icon = "🔄", cat = "HYPER"),
        Item("hc_plank", "Plank Drop", icon = "🪵", cat = "HYPER"),
        Item("hc_swing", "Swing Cut", icon = "✂️", cat = "HYPER"),
        Item("hc_catch", "Sky Catch", icon = "🍏", cat = "HYPER"),
        Item("hc_lanes", "Lane Dodge", icon = "🚗", cat = "HYPER"),
        Item("hc_peg", "Peg Drop", icon = "🎯", cat = "HYPER"),
        Item("hc_stop", "Stop Zone", icon = "⏹️", cat = "HYPER"),
        Item("hc_match", "Match Dot", icon = "🔵", cat = "HYPER"),
        Item("hc_bridge", "Stretch Bridge", icon = "🌉", cat = "HYPER"),
        Item("hc_keepup", "Keep Up", icon = "🏐", cat = "HYPER"),
        Item("hc_gaphop", "Gap Hop", icon = "🦘", cat = "HYPER"),
        Item("hc_ring", "Ring Dodge", icon = "💠", cat = "HYPER"),
        Item("hc_chute", "Color Chute", icon = "🎨", cat = "HYPER"),
        Item("hc_sling", "Sling Shot", icon = "🏹", cat = "HYPER"),
        Item("hc_ramp", "Ramp Draw", icon = "✏️", cat = "HYPER"),
        Item("hc_tap", "Quick Tap", icon = "👆", cat = "HYPER"),
        Item("hc_slice", "Slice Line", icon = "🍉", cat = "HYPER"),
        Item("hc_zig", "Zig Path", icon = "⚡", cat = "HYPER"),
        Item("hc_orbit", "Moon Hop", icon = "🌙", cat = "HYPER"),
        Item("hc_fill", "Fill Line", icon = "🥛", cat = "HYPER"),
        Item("pz_slide", "Slide Tiles", icon = "🧩", cat = "PUZZLE"),
        Item("pz_ring", "Row Shift", icon = "🔀", cat = "PUZZLE"),
        Item("pz_pipe", "Pipe Connect", icon = "🚰", cat = "PUZZLE"),
        Item("pz_beam", "Light Bounce", icon = "🔦", cat = "PUZZLE"),
        Item("pz_symm", "Mirror Image", icon = "🪞", cat = "PUZZLE"),
        Item("pz_sokoban", "Box Push", icon = "📦", cat = "PUZZLE"),
        Item("pz_gravity", "Gravity Drop", icon = "⬇️", cat = "PUZZLE"),
        Item("pz_nono", "Picture Clues", icon = "🖼️", cat = "PUZZLE"),
        Item("pz_lock", "Tumbler Lock", icon = "🔐", cat = "PUZZLE"),
        Item("pz_trace", "Trace Route", icon = "🧭", cat = "PUZZLE"),
        Item("pz_sumpair", "Pair Sums", icon = "➕", cat = "PUZZLE"),
        Item("pz_colorrow", "Hue Row", icon = "🌈", cat = "PUZZLE"),
        Item("pz_flood", "Fill Swap", icon = "🎨", cat = "PUZZLE"),
        Item("pz_pancake", "Pancake Flip", icon = "🥞", cat = "PUZZLE"),
        Item("pz_ops", "Sign Chain", icon = "🧮", cat = "PUZZLE"),
        Item("pz_bin", "Bit Flip", icon = "🔢", cat = "PUZZLE"),
        Item("pz_parity", "Odd Even Hop", icon = "🐸", cat = "PUZZLE"),
        Item("pz_herd", "Arrow Herd", icon = "🏹", cat = "PUZZLE"),
        Item("pz_roll", "Roll Die", icon = "🎲", cat = "PUZZLE"),
        Item("ar_guard", "Star Guard", icon = "🛸", cat = "ARCADE"),
        Item("ar_turret", "Ring Turret", icon = "🔫", cat = "ARCADE"),
        Item("ar_drop", "Bomb Run", icon = "💣", cat = "ARCADE"),
        Item("ar_reflect", "Mirror Shot", icon = "🔦", cat = "ARCADE"),
        Item("ar_brick", "Brick Smash", icon = "🧱", cat = "ARCADE"),
        Item("ar_twin", "Twin Balls", icon = "🟦", cat = "ARCADE"),
        Item("ar_wall", "Wall Tennis", icon = "🎾", cat = "ARCADE"),
        Item("ar_duel", "Court Duel", icon = "🏓", cat = "ARCADE"),
        Item("ar_vpong", "Side Ricochet", icon = "🏸", cat = "ARCADE"),
        Item("ar_worm", "Neon Worm", icon = "🐍", cat = "ARCADE"),
        Item("ar_ring", "Ring Snake", icon = "🌀", cat = "ARCADE"),
        Item("ar_orbit", "Orbit Dodge", icon = "🪐", cat = "ARCADE"),
        Item("ar_split", "Rock Split", icon = "☄️", cat = "ARCADE"),
        Item("ar_jump", "Hop Run", icon = "🦘", cat = "ARCADE"),
        Item("ar_gate", "Low Gate", icon = "🚧", cat = "ARCADE"),
        Item("ar_flip", "Gravity Flip", icon = "🔁", cat = "ARCADE"),
        Item("ar_lanes", "Coin Lanes", icon = "🛣️", cat = "ARCADE"),
        Item("ar_swerve", "Swerve Rush", icon = "🚗", cat = "ARCADE"),
        Item("ar_climb", "Sky Bounce", icon = "🧗", cat = "ARCADE"),
        Item("ar_chimney", "Chimney Hop", icon = "🪜", cat = "ARCADE"),
        Item("sim_drive", "Night Highway", icon = "🏎️", cat = "SIMULATION"),
        Item("sim_glide", "Canyon Glider", icon = "🪂", cat = "SIMULATION"),
        Item("sim_maze", "Grid Walker", icon = "🧭", cat = "SIMULATION"),
        Item("sim_tower", "Tower Drop", icon = "🏗️", cat = "SIMULATION"),
        Item("sim_roll", "Tilt Board", icon = "🎱", cat = "SIMULATION"),
        Item("sim_tunnel", "Tube Rush", icon = "🌀", cat = "SIMULATION"),
        Item("sim_hpipe", "Halfpipe Jump", icon = "🛹", cat = "SIMULATION"),
        Item("sim_rail", "Rail Switch", icon = "🚆", cat = "SIMULATION"),
        Item("sim_hoops", "Pitch Shot", icon = "🏀", cat = "SIMULATION"),
        Item("sim_range", "Target Range", icon = "🎯", cat = "SIMULATION"),
        Item("sim_dock", "Ferry Dock", icon = "⛴️", cat = "SIMULATION"),
        Item("sim_swing", "Rope Swing", icon = "🪢", cat = "SIMULATION"),
        Item("sim_orbit", "Orbit Hop", icon = "🪐", cat = "SIMULATION"),
        Item("sim_fork", "Warehouse Forklift", icon = "📦", cat = "SIMULATION"),
        Item("sim_crane", "Claw Crane", icon = "🧸", cat = "SIMULATION"),
        Item("st2_domino", "Domino Chain", icon = "🀄", cat = "STRESS"),
        Item("st2_slice", "Fruit Slice", icon = "🍉", cat = "STRESS"),
        Item("st2_sorter", "Color Sorter", icon = "🔀", cat = "STRESS"),
        Item("st2_simon", "Bell Sequence", icon = "🔔", cat = "STRESS"),
        Item("st2_memory", "Card Match", icon = "🎴", cat = "STRESS"),
        Item("st2_mandala", "Symmetry Drawing", icon = "🌸", cat = "STRESS"),
        Item("st2_follow", "Light Tracker", icon = "💡", cat = "STRESS"),
        Item("st2_pour", "Rain Bucket", icon = "🌧️", cat = "STRESS"),
        Item("st2_tangle", "Untangle", icon = "🧶", cat = "STRESS"),
        Item("st2_odometer", "Odometer", icon = "🔢", cat = "STRESS"),
        Item("st2_zip", "Zipper", icon = "🤐", cat = "STRESS"),
        Item("st2_mix", "Mix Colors", icon = "🎨", cat = "STRESS"),
        Item("sp_penalty", "Penalty Kick", icon = "⚽", cat = "SPORT"),
        Item("sp_hoops", "Hoop Shot", icon = "🏀", cat = "SPORT"),
        Item("sp_bowl", "Lane Bowl", icon = "🎳", cat = "SPORT"),
        Item("sp_pingpong", "Table Rally", icon = "🏓", cat = "SPORT"),
        Item("sp_archery", "Bow Sway", icon = "🏹", cat = "SPORT"),
        Item("sp_slalom", "Ski Slalom", icon = "⛷️", cat = "SPORT"),
        Item("sp_skate", "Ramp Trick", icon = "🛹", cat = "SPORT"),
        Item("sp_keeper", "Goal Keeper", icon = "🧤", cat = "SPORT"),
        Item("sp_puck", "Rink Shot", icon = "🏒", cat = "SPORT"),
        Item("sp_putt", "Green Putt", icon = "⛳", cat = "SPORT"),
        Item("sp_hurdle", "Hurdles", icon = "🏃", cat = "SPORT"),
        Item("sp_jumprope", "Rope Skip", icon = "🪢", cat = "SPORT"),
        Item("sp_rowing", "Row Pace", icon = "🚣", cat = "SPORT"),
        Item("sp_catch", "Disc Catch", icon = "🥏", cat = "SPORT"),
        Item("sp_juggle", "Air Bump", icon = "🤹", cat = "SPORT"),
        Item("sp_reflex", "Foil Parry", icon = "🤺", cat = "SPORT"),
        Item("sp_sprint", "Sprint Burst", icon = "💨", cat = "SPORT"),
        Item("sp_twist", "Spin Stop", icon = "🤸", cat = "SPORT"),
        Item("sp_curling", "Stone Slide", icon = "🥌", cat = "SPORT"),
        Item("sp_javelin", "Javelin", icon = "🏅", cat = "SPORT"),
        Item("wd_anagram", "Unscramble", icon = "🔀", cat = "WORDS"),
        Item("wd_anagram_hard", "Long Unscramble", icon = "🧩", cat = "WORDS"),
        Item("wd_ladder", "Word Ladder", icon = "🪜", cat = "WORDS"),
        Item("wd_ladder_tough", "Tough Ladder", icon = "🧗", cat = "WORDS"),
        Item("wd_drop", "Letter Drop", icon = "⬇️", cat = "WORDS"),
        Item("wd_drop_fast", "Fast Drop", icon = "⚡", cat = "WORDS"),
        Item("wd_cross", "Mini Cross", icon = "🧱", cat = "WORDS"),
        Item("wd_cross_big", "Big Cross", icon = "🧭", cat = "WORDS"),
        Item("wd_missing", "Missing Letter", icon = "🔤", cat = "WORDS"),
        Item("wd_vowel", "Vowel Hunt", icon = "🅰️", cat = "WORDS"),
        Item("wd_wsearch", "Word Search", icon = "🔎", cat = "WORDS"),
        Item("wd_wsearch_big", "Big Search", icon = "🗺️", cat = "WORDS"),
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
        Item("rh_drumecho", "Drum Echo", icon = "🥁", cat = "RHYTHM"),
        Item("rh_melody", "Melody Copy", icon = "🎵", cat = "RHYTHM"),
        Item("rh_rain", "Note Rain", icon = "🌧️", cat = "RHYTHM"),
        Item("rh_piano", "Piano Tiles", icon = "🎹", cat = "RHYTHM"),
        Item("rh_bass", "Bass Walk", icon = "🎸", cat = "RHYTHM"),
        Item("rh_metro", "Metro Catch", icon = "🕰️", cat = "RHYTHM"),
        Item("rh_chord", "Chord Match", icon = "🎼", cat = "RHYTHM"),
        Item("rh_clap", "Clap Count", icon = "👏", cat = "RHYTHM"),
        Item("rh_stereo", "Side Call", icon = "🔊", cat = "RHYTHM"),
        Item("rh_ladder", "Higher Lower", icon = "📶", cat = "RHYTHM"),
        Item("rh_tempo", "Tempo Tap", icon = "👆", cat = "RHYTHM"),
        Item("rh_groove", "Groove Copy", icon = "🎶", cat = "RHYTHM"),
        Item("rh_sweep", "Sweep Catch", icon = "🌀", cat = "RHYTHM"),
        Item("rh_beatmake", "Beat Maker", icon = "🎛️", cat = "RHYTHM"),
        Item("rh_stack", "Beat Stack", icon = "🧱", cat = "RHYTHM"),
        Item("rh_floor", "Dance Floor", icon = "💃", cat = "RHYTHM"),
        Item("rh_spin", "Spin Mark", icon = "💿", cat = "RHYTHM"),
        Item("rh_gap", "Gap Filler", icon = "🕳️", cat = "RHYTHM"),
        Item("kd_mix", "Colour Mix", icon = "🎨", cat = "PUZZLE"),
        Item("kd_shapesort", "Shape Sort", icon = "🔺", cat = "PUZZLE"),
        Item("kd_pattern", "Pattern Copy", icon = "🟪", cat = "PUZZLE"),
        Item("kd_dots", "Connect Dots", icon = "🔢", cat = "PUZZLE"),
        Item("kd_count", "Count Animals", icon = "🐰", cat = "PUZZLE"),
        Item("kd_paint", "Paint by Number", icon = "🖌️", cat = "PUZZLE"),
        Item("kd_maze", "Kids Maze", icon = "🌀", cat = "PUZZLE"),
        Item("kd_memanimal", "Animal Memory", icon = "🐻", cat = "PUZZLE"),
        Item("kd_feed", "Feed the Monster", icon = "👾", cat = "PUZZLE"),
        Item("kd_colour", "Fill the Blobs", icon = "🖍️", cat = "PUZZLE"),
        Item("kd_bigsmall", "Big or Small", icon = "⚪", cat = "PUZZLE"),
        Item("kd_rainbow", "Rainbow Order", icon = "🌈", cat = "PUZZLE"),
        Item("kd_odd", "Odd Square", icon = "🔍", cat = "PUZZLE"),
        Item("kd_catch", "Dot Catch", icon = "🧺", cat = "ARCADE"),
        Item("kd_bubble", "Bubble Pop", icon = "🫧", cat = "ARCADE"),
        Item("kd_stack", "Tower", icon = "🧱", cat = "PUZZLE"),
        Item("kd_shadow", "Shadow Match", icon = "🐱", cat = "PUZZLE"),
        Item("kd_mirror", "Mirror Picture", icon = "🪞", cat = "PUZZLE"),
        Item("kd_garden", "Flower Garden", icon = "🌷", cat = "PUZZLE"),
        Item("kd_next", "What Comes Next", icon = "➡️", cat = "PUZZLE"),
        Item("st3_tear", "Paper Tear", icon = "📜", cat = "STRESS"),
        Item("st3_breath", "Slow Breath", icon = "🫁", cat = "STRESS"),
        Item("st3_gears", "Gear Fidget", icon = "⚙️", cat = "STRESS"),
        Item("fc2_numword", "Number Words", icon = "🔢", cat = "QUIZ"),
        Item("fc2_capital", "Capital Flash", icon = "🏳️", cat = "QUIZ"),
        Item("fc2_scramble", "Letter Recall", icon = "🔠", cat = "QUIZ"),
        Item("s4_ski", "Slalom Ski", icon = "⛷️", cat = "SIMULATION"),
        Item("s4_cannon", "Ballistic Cannon", icon = "💣", cat = "SIMULATION"),
        Item("s4_heli", "Crate Drop", icon = "🚁", cat = "SIMULATION"),
    )
    private val EXTRA_DESC = mapOf(
        "pong" to "Vertical neon pong: spin, power orbs and an increasingly smart CPU.",
        "flappy" to "Tap to flap: moving pipes, shield, slow-down, perfect pass bonus.",
        "stack" to "Stack moving blocks.",
        "maze" to "Navigate random mazes.",
        "platformer" to "Bounce for gems.",
        "runner" to "Dodge boulders.",
        "party" to "Obstacle course.",
        "higherlower" to "Guess the next card.",
        "rps" to "Beat adaptive AI.",
        "reaction" to "Tap when green.",
        "whack" to "Whack the moles.",
        "fruitcatch" to "Catch fruit, dodge bombs.",
        "pianotiles" to "Hit falling notes.",
        "dodge" to "Dodge meteors.",
        "shooter" to "Destroy alien waves.",
        "mech" to "Heat & energy.",
        "siege" to "Hold the wall.",
        "battleroyale" to "Eliminate rivals.",
        "drone" to "Drone shooter.",
        "zone" to "Collect orbs.",
        "missile" to "Homing missiles.",
        "tron" to "Outlive riders.",
        "slingshot" to "Demolish the wall.",
        "memory" to "Match card pairs.",
        "ttt" to "Beat the AI.",
        "simon" to "Repeat sequence.",
        "numberorder" to "Tap 1–12 in order.",
        "lightsout" to "All lights off.",
        "hangman" to "Guess the word.",
        "endzone" to "Survive fallout.",
        "basket" to "Score baskets.",
        "football" to "Shoot goals.",
        "tennis" to "Fast rallies.",
        "darts" to "Hit the bullseye.",
        "impostor" to "Tasks & suspects.",
        "space3d" to "Pseudo-3D tunnel.",
        "mancala" to "Sow & capture.",
        "mastermind" to "Crack the code.",
        "fifteen" to "Slide into order.",
        "boulder" to "Grab diamonds.",
        "hanoi" to "Move the tower.",
        "pegsol" to "One peg left.",
        "shutbox" to "Close all numbers.",
        "dicepoker" to "Poker hands.",
        "wordsearch" to "Step on letters.",
        "scramble" to "Rebuild words.",
        "mathblitz" to "Solve equations.",
        "trivia" to "Answer quizzes.",
        "life" to "Grow cells.",
        "sandbox" to "Paint falling sand.",
        "duckhunt" to "Shoot the ducks.",
        "frogger" to "Cross the road.",
        "bomber" to "Blast crates.",
        "colorswitch" to "Match the ring.",
        "gravity" to "Flip gravity.",
        "nightswarm" to "Auto-fire survival.",
        "lander" to "Soft landings.",
        "artillery" to "Aim & charge.",
        "tinyrts" to "Spawn units.",
        "parking" to "Maneuver in.",
        "delivery" to "Pick & drop.",
        "sub" to "Torpedo ships.",
        "penalty" to "Beat the keeper.",
        "airhockey" to "First to 3.",
        "homerun" to "Swing timing.",
        "traffic" to "Toggle lights.",
        "atc" to "Clear planes.",
        "plinko" to "Drop into slots.",
        "roulette" to "Red or black.",
        "blackjack" to "Beat the dealer.",
        "stock" to "Buy low sell high.",
        "barista" to "Serve orders.",
        "fishing" to "Cast & reel.",
        "ski" to "Race the gates.",
        "burger" to "Stack the order.",
        "horse" to "Bet on horses.",
        "p2nono" to "Solve the hidden picture using the number clues. Drag to paint.",
        "p2flow" to "Connect the matching colored dots by dragging.",
        "p2blocks" to "Drag blocks onto the 10x10 grid, fill rows/columns, and clear them.",
        "p2match" to "Match 3 gems, use special gems and chains to reach the target score.",
        "p2rush" to "Slide the cars and get the red car to the exit.",
        "p2pop" to "Pop the balloons one by one. The easiest way to shake off stress.",
        "p2subway" to "Change lanes, jump over blocks, collect the pieces.",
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
        "p1_galaga" to "Hit the formations, defeat the boss on wave 5.",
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
        "st_squeeze" to "Hold, release in the green.",
        "st_spinner" to "Drag to spin the spinner.",
        "st_slime" to "Pull the slime, release in the ring.",
        "st_clicky" to "Tap to click for 20 seconds.",
        "st_toggle" to "The key also flips the one to its right. Match the lamps.",
        "st_sand" to "Drag the sand to clear it.",
        "st_beads" to "Turn the beads; click each time one crosses the mark.",
        "st_magnet" to "Pull the dust into the bowl with the magnet.",
        "st_dial" to "Turn the dial, release at the right angle.",
        "st_stress" to "Squeeze the ball, the stress bar must not run out.",
        "st_spring" to "Pull the ball back, release, hit the target.",
        "st_rhythm" to "Tap when the ring reaches the target.",
        "st_jelly" to "Tap a jelly, let the wave spread.",
        "fc_memory" to "Find every matching pair.",
        "fc_match" to "Pair each picture with its word.",
        "fc_tf" to "Is the sum right? Decide fast.",
        "fc_recall" to "Repeat the growing tile sequence.",
        "fc_spell" to "Spell the word from its picture.",
        "fc_digits" to "Remember the digits, type them back.",
        "fc_stroop" to "Tap the ink colour, not the word.",
        "fc_flash" to "Flip, recall, mark it known.",
        "fc_odd" to "Spot the different emoji in time.",
        "fc_math" to "Mental maths, four answers.",
        "fc_shade" to "Find the tile with a different shade.",
        "fc_seq" to "Find the next number in the pattern.",
        "fc_missing" to "Remember where each item sat.",
        "fc_hang" to "Guess the letters before the hearts run out.",
        "fc_sort" to "Drop each item into the right bin.",
        "hc_flip" to "Spikes on both sides. Flip.",
        "hc_plank" to "Stack the planks, keep them sharp.",
        "hc_swing" to "Let go at the right moment.",
        "hc_catch" to "Fruit down, rocks out.",
        "hc_lanes" to "Find the gap, every row.",
        "hc_peg" to "Bounce into the big buckets.",
        "hc_stop" to "Timing, shrinking green.",
        "hc_match" to "Find the same colour, fast.",
        "hc_bridge" to "Long enough, not too long.",
        "hc_keepup" to "Never let it touch the floor.",
        "hc_gaphop" to "Run forever, jump the holes.",
        "hc_ring" to "Round and round, dodge the blocks.",
        "hc_chute" to "Right colour, right bin.",
        "hc_sling" to "Five shots. Knock them all.",
        "hc_ramp" to "One line. Make it count.",
        "hc_tap" to "Catch them before they fade.",
        "hc_slice" to "Cut the fruit, skip the bombs.",
        "hc_zig" to "Stay inside the lane.",
        "hc_orbit" to "Jump from world to world.",
        "hc_fill" to "Pour to the green.",
        "pz_slide" to "Slide tiles back into order.",
        "pz_ring" to "Tap a tile to shift its row or column.",
        "pz_pipe" to "Turn the pipes to carry the flow across.",
        "pz_beam" to "Turn the mirrors to bounce the beam to the sensor.",
        "pz_symm" to "Fill the right side so it mirrors the left.",
        "pz_sokoban" to "Swipe to push every box onto a target.",
        "pz_gravity" to "Swipe to change gravity and drop the ball in.",
        "pz_nono" to "Use the numbers to reveal the picture.",
        "pz_lock" to "Find the code. Lamps show the right dials.",
        "pz_trace" to "Walk in one line through the numbers in order.",
        "pz_sumpair" to "Clear two tiles that add up to the target.",
        "pz_colorrow" to "Swap tiles into rainbow order.",
        "pz_flood" to "Pick a colour to repaint the patch until it is one colour.",
        "pz_pancake" to "Flip stacks to sort by size.",
        "pz_ops" to "Set the signs so the chain hits the target.",
        "pz_bin" to "Flip bits to make the target number.",
        "pz_parity" to "Hop between odd and even numbers to the star.",
        "pz_herd" to "Turn each arrow to face its matching exit.",
        "pz_roll" to "Roll the die onto the target with the right top face.",
        "ar_guard" to "Stop the descending swarm.",
        "ar_turret" to "Blobs fall, the turret answers.",
        "ar_drop" to "Bomb the targets before they escape.",
        "ar_reflect" to "The beam bounces off the walls.",
        "ar_brick" to "Clear the wall with one ball.",
        "ar_twin" to "Two balls, tougher bricks.",
        "ar_wall" to "Keep the ball up. It speeds up.",
        "ar_duel" to "First to five points.",
        "ar_vpong" to "A rally against the side wall.",
        "ar_worm" to "Eat, grow, avoid yourself.",
        "ar_ring" to "A snake on a ring track.",
        "ar_orbit" to "Orbit the planet, dodge the rocks.",
        "ar_split" to "Big rocks break into smaller ones.",
        "ar_jump" to "Spikes ahead.",
        "ar_gate" to "Spikes and bars ahead.",
        "ar_flip" to "Flip the pull, avoid the blocks.",
        "ar_lanes" to "Grab coins, skip the cars.",
        "ar_swerve" to "Traffic in five lanes.",
        "ar_climb" to "Bounce up the platforms.",
        "ar_chimney" to "Spikes on both walls.",
        "sim_drive" to "Steer the curves, dodge the traffic.",
        "sim_glide" to "Tap to climb, grab the rings.",
        "sim_maze" to "Find the gold exit in the dark maze.",
        "sim_tower" to "Drop the sliding block on the stack.",
        "sim_roll" to "Tilt the board. Collect gems, skip holes.",
        "sim_tunnel" to "Slip through the gaps in the tunnel.",
        "sim_hpipe" to "Jump the gaps in the pipe.",
        "sim_rail" to "Switch tracks, grab passengers, dodge trains.",
        "sim_hoops" to "Lock the power meter at the right moment.",
        "sim_range" to "Aim with the keys, tap to fire.",
        "sim_dock" to "Brake and stop inside the pier slot.",
        "sim_swing" to "Let go at the right moment to land.",
        "sim_orbit" to "Switch orbit lanes, grab gems, dodge rocks.",
        "sim_fork" to "Carry pallets onto the green pads.",
        "sim_crane" to "Drop the claw, grip the prize.",
        "st2_domino" to "Tap, and the chain falls. Gaps break the chain.",
        "st2_slice" to "Slice the flying balls by dragging.",
        "st2_sorter" to "Tap left or right to send the ball to the same-colored box.",
        "st2_simon" to "Repeat the bell order. The sequence grows each turn.",
        "st2_memory" to "Find the matching shape cards.",
        "st2_mandala" to "Draw, and each line is mirrored to multiply.",
        "st2_follow" to "Follow the bright ball with your finger.",
        "st2_pour" to "Drag the bucket and catch the drops.",
        "st2_tangle" to "Drag the knots so the lines don't cross.",
        "st2_odometer" to "Slide the wheels to set the target number.",
        "st2_zip" to "Pull the handle all the way. Let go and it opens.",
        "st2_mix" to "Hold the jumpsuits, mix the color on top.",
        "sp_penalty" to "Aim away from the keeper.",
        "sp_hoops" to "Stop the meter in the green zone.",
        "sp_bowl" to "Roll under the pins, knock them down.",
        "sp_pingpong" to "Keep the ball in play.",
        "sp_archery" to "Loose the arrow when the target is slowest.",
        "sp_slalom" to "Drag through every gate.",
        "sp_skate" to "Tap at the top of the swing.",
        "sp_keeper" to "Slide the keeper under each shot.",
        "sp_puck" to "Push the puck into the top mouth.",
        "sp_putt" to "Pull back, release, sink it.",
        "sp_hurdle" to "Jump each hurdle in time.",
        "sp_jumprope" to "Jump while the rope is low.",
        "sp_rowing" to "Alternate left and right strokes.",
        "sp_catch" to "Slide the basket under each disc.",
        "sp_juggle" to "Tap under the ball to keep it up.",
        "sp_reflex" to "Tap when the rings meet.",
        "sp_sprint" to "Tap fast to keep your speed.",
        "sp_twist" to "Stop the spin on the gold sector.",
        "sp_curling" to "Lock the power, land near the house.",
        "sp_javelin" to "Throw when the angle suits the wind.",
        "wd_anagram" to "Rebuild the scrambled word.",
        "wd_anagram_hard" to "Longer words, same idea.",
        "wd_ladder" to "Change one letter at a time.",
        "wd_ladder_tough" to "More options, fewer lives.",
        "wd_drop" to "Catch the letter the word needs.",
        "wd_drop_fast" to "Faster letters, longer words.",
        "wd_cross" to "Fill the crossing words.",
        "wd_cross_big" to "Same grid, only two lives.",
        "wd_missing" to "Pick the letter that fits the gap.",
        "wd_vowel" to "Only vowels are missing.",
        "wd_wsearch" to "Trace the hidden words.",
        "wd_wsearch_big" to "Bigger grid, more words.",
        "wd_typing" to "Type the word before time runs out.",
        "wd_typing_blitz" to "Half the time.",
        "wd_rhyme" to "Find the word that rhymes.",
        "wd_rhyme_rush" to "Four choices instead of three.",
        "wd_sort" to "Drop each word in its bin.",
        "wd_sort_rush" to "Four bins, a clock on each word.",
        "wd_emoji" to "Guess the word from two emoji.",
        "wd_emoji_triple" to "Three emoji, four choices.",
        "rh_pulse" to "Tap when the ring meets the circle.",
        "rh_offbeat" to "Tap between the clicks.",
        "rh_drumecho" to "Copy the drum pattern.",
        "rh_melody" to "Repeat the growing tune.",
        "rh_rain" to "Tap the notes on the line.",
        "rh_piano" to "Tap the dark tile in each row.",
        "rh_bass" to "Pick the bass row on each step.",
        "rh_metro" to "Tap as the swing meets the tick.",
        "rh_chord" to "Name the chord you hear.",
        "rh_clap" to "How many claps?",
        "rh_stereo" to "Which side did the sound come from?",
        "rh_ladder" to "Was the second note higher?",
        "rh_tempo" to "Tap back the tempo you heard.",
        "rh_groove" to "Tap back the rhythm you heard.",
        "rh_sweep" to "Tap as the dot crosses the line.",
        "rh_beatmake" to "Place the beats that are missing.",
        "rh_stack" to "Drop each block on the beat.",
        "rh_floor" to "Tap the pad that lights on the beat.",
        "rh_spin" to "Tap as the marker reaches the top.",
        "rh_gap" to "Tap during the silent step.",
        "kd_mix" to "Which colour do these two make?",
        "kd_shapesort" to "Drop each shape in its bin.",
        "kd_pattern" to "Remember the squares, tap them back.",
        "kd_dots" to "Tap the numbers in order.",
        "kd_count" to "How many animals are there?",
        "kd_paint" to "Paint each square with its number colour.",
        "kd_maze" to "Step to the star.",
        "kd_memanimal" to "Find every matching animal pair.",
        "kd_feed" to "Catch only the food it wants.",
        "kd_colour" to "Colour every blob.",
        "kd_bigsmall" to "Tap the side with the bigger shape.",
        "kd_rainbow" to "Tap the colours from red to violet.",
        "kd_odd" to "Find the square that is different.",
        "kd_catch" to "Move the basket, catch the dots.",
        "kd_bubble" to "Pop the bubbles.",
        "kd_stack" to "Drop each block onto the one below.",
        "kd_shadow" to "Which animal makes this shadow?",
        "kd_mirror" to "Copy the left side onto the right.",
        "kd_garden" to "Plant a flower in every patch.",
        "kd_next" to "Pick the shape that continues the pattern.",
        "st3_tear" to "Tear the paper along the dotted line. Don't drift off it.",
        "st3_breath" to "Hold to breathe in, release inside the ring. Keep a calm pace.",
        "st3_gears" to "Tap gears to turn them. Neighbours that turn together mesh.",
        "fc2_numword" to "Memorize the number, then pick its English word.",
        "fc2_capital" to "A country flashes. Pick its capital.",
        "fc2_scramble" to "Memorize the word, then rebuild it from shuffled letters.",
        "s4_ski" to "Steer through the gates as they rush at you.",
        "s4_cannon" to "Aim with up and down, hold to charge, release to fire.",
        "s4_heli" to "Fly over the pad and drop the crate where it will land.",
    )

    /** Every game of the page: the first fifty, then all the others, so the shelf shows the whole collection. */
    // the stress toys live inside Stress Toys, not one by one on the shelf
    // the variants of one game are one entry: its skins are picked when it starts (the page's own list does the same, see "one game per engine")
    private val MERGED = listOf(
        Item("sortit", "Sort It", icon = "🧪", cat = "PUZZLE") to listOf("p10_tubes", "p10_birds", "p10_balls", "p10_crates", "p10_potions", "p10_jars"),
        Item("hillrace", "Hill Race", icon = "🏔️", cat = "RACING") to listOf("p12_hill_car", "p12_hill_bmx", "p12_hill_haul", "p12_hill_tank", "p12_hill_moon", "p12_hill_monster", "p12_hill_ice", "hillclimb"),
        Item("quizzer", "Quiz Show", icon = "❓", cat = "QUIZ") to listOf("p13_mil", "p13_mil_hist", "p13_mil_sci", "p13_mil_geo", "p13_blitz_all", "p13_blitz_sport", "p13_riddle", "p13_duel", "p13_duel_pro"),
        Item("wordhunt", "Word Hunt", icon = "🔤", cat = "WORD") to listOf("p13_wd5", "p13_wd4", "p13_wd6", "p13_wdanimal", "p13_wdcity", "p13_wdfood", "p13_wdblitz", "p13_wdduo"),
        Item("wordplay", "Word Play", icon = "🅰️", cat = "WORD") to listOf("wd_rhyme", "wd_rhyme_rush", "wd_sort", "wd_sort_rush", "wd_typing", "wd_typing_blitz"),
        Item("kidsmatch", "Colour & Match", icon = "🎨", cat = "PUZZLE") to listOf("kd_colour", "kd_shadow", "kd_mirror"),
        Item("logicbits", "Logic Bits", icon = "🧩", cat = "PUZZLE") to listOf("pz_bin", "pz_roll", "pz_trace"),
        Item("kitchen", "Kitchen Rush", icon = "🍳", cat = "ARCADE") to listOf("barista", "burger"),
        Item("digpush", "Dig & Push", icon = "💎", cat = "PUZZLE") to listOf("boulder", "sokoban"),
        Item("holdline", "Hold the Line", icon = "🏰", cat = "ACTION") to listOf("siege", "td"),
        Item("tiltfly", "Tilt & Fly", icon = "🌀", cat = "ACTION") to listOf("n16_tilt", "n03_marble_tilt", "n01_thrust_tunnel"),
    )
    private val MERGED_OF: Map<String, Item> = MERGED.flatMap { (m, ids) -> ids.map { it to m } }.toMap()

    val LIST: List<Item> = (CURATED + EXTRA.filter { e -> e.cat != "STRESS" && CURATED.none { it.id == e.id } })
        .map { MERGED_OF[it.id] ?: it }.distinctBy { it.id }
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
        "tetris" to ("Stack falling blocks and clear lines." to "Düşen blokları diz, satırları temizle."),
        "sudoku" to ("Fill the 4×4 grid with no repeats." to "4×4 tabloyu tekrarsız doldur."),
        "minesweeper" to ("Open safe cells and avoid the mines." to "Güvenli kareleri aç, mayınlardan kaç."),
        "watersort" to ("Pour water until every tube holds one colour." to "Her tüpte tek renk kalana dek suyu aktar."),
        "sokoban" to ("Push crates onto the marks." to "Kasaları işaretli yerlere it."),
        "checkers" to ("Capture all of the other player's pieces." to "Rakibin tüm taşlarını ye."),
        "othello" to ("Flip the other colour by surrounding it." to "Rakibin rengini kuşatarak çevir."),
        "connect4" to ("Line up four discs before your rival." to "Rakibinden önce dört taşı yan yana getir."),
        "battleship" to ("Guess where the enemy ships are and sink them." to "Düşman gemilerinin yerini tahmin edip batır."),
        "bubble" to ("Shoot bubbles and pop groups of three or more." to "Balon at, üç ve fazlasını patlat."),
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
        "runner3d" to ("Run through a 3D city and dodge the obstacles." to "3D şehirde engellerden kaçarak koş."),
    )

    /** What the game is, in the phone's language. */
    fun desc(pkg: String): String = DESC[pkg.removePrefix(PREFIX)]?.let { com.umutk.pulse.tr(it.first, it.second) } ?: EXTRA_DESC[pkg.removePrefix(PREFIX)].orEmpty()

    /** Built-in games taken off the shelf by hand (the shelf's back cover), until they are brought back in the settings. */
    fun removed(c: Context): Set<String> = prefs(c).getStringSet("megaRemoved", emptySet()) ?: emptySet()
    fun remove(c: Context, pkg: String) { prefs(c).edit().putStringSet("megaRemoved", removed(c) + pkg.removePrefix(PREFIX)).apply() }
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
        // drawn each time (a few milliseconds) and not kept on the phone: 330 of these as files took about 50 MB
        val item = LIST.firstOrNull { it.id == id } ?: return null
        return made(item)
    }

    /** A 400 x 600 picture: a colour of its own (from its name), the game's mark large in the upper part, its group above and its name below. */
    private fun made(item: Item): android.graphics.Bitmap {
        val w = 400; val h = 600
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(bmp)
        val hue = (kotlin.math.abs(item.id.hashCode()) % 360).toFloat()
        val top = android.graphics.Color.HSVToColor(floatArrayOf(hue, .62f, .85f)); val bottom = android.graphics.Color.HSVToColor(floatArrayOf((hue + 24f) % 360f, .75f, .30f))
        cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), android.graphics.Paint().apply { shader = android.graphics.LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, android.graphics.Shader.TileMode.CLAMP) })
        cv.drawCircle(w * .5f, 250f, 150f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF })
        if (item.icon.isNotEmpty()) cv.drawText(item.icon, w / 2f, 250f + 70f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 190f; textAlign = android.graphics.Paint.Align.CENTER })
        if (item.cat.isNotEmpty()) cv.drawText(item.cat, w / 2f, 62f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt(); textSize = 26f; letterSpacing = .2f; textAlign = android.graphics.Paint.Align.CENTER; isFakeBoldText = true })
        val tp = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = 46f; isFakeBoldText = true; setShadowLayer(8f, 0f, 3f, 0xAA000000.toInt()) }
        val lay = android.text.StaticLayout.Builder.obtain(item.name, 0, item.name.length, tp, w - 60).setAlignment(android.text.Layout.Alignment.ALIGN_CENTER).setMaxLines(3).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
        cv.save(); cv.translate(30f, 440f); lay.draw(cv); cv.restore()
        return bmp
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

/** One built-in game, full screen. The page is the whole collection; the chosen game is started in it, and the page's own list is never shown. */
class MegaGameActivity : Activity() {
    private var web: WebView? = null
    private var started = false
    private val host = "mega.pulse.local"

    inner class Bridge {
        /** The page went back to its own list (the game was left): this window closes, the shelf is under it. */
        @JavascriptInterface fun hubShown() { runOnUiThread { if (started) finish() } }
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
        val w = WebView(this)
        web = w
        w.setBackgroundColor(Color.BLACK)
        w.alpha = 0f
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        w.settings.mediaPlaybackRequiresUserGesture = false
        w.settings.textZoom = 100
        w.settings.allowFileAccess = false
        w.isLongClickable = false
        w.setOnLongClickListener { true }
        w.addJavascriptInterface(Bridge(), "AndroidBridge")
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
                        path == "/lostpath/index.html" -> runCatching { WebResourceResponse("text/html", "utf-8", assets.open("lostpath/index.html")) }.getOrNull()
                        name == "three.min.js" -> runCatching { WebResourceResponse("application/javascript", "utf-8", assets.open("mega/three.min.js")) }.getOrNull()
                        path.startsWith("/lostpath/amb/") && name.matches(Regex("[a-z_]+\\.ogg")) -> java.io.File(filesDir, "extras/bundled/ambient/$name").takeIf { it.isFile && it.length() > 0 }
                            ?.let { WebResourceResponse("audio/ogg", null, java.io.FileInputStream(it)) } ?: nf
                        else -> nf
                    }
                }
                // the textures next to the page (terrain, terrain2, terrain3, items, gui/, env/, mobs/; names may hold digits): VoxelCraft's hotbar, hearts, sky and creatures were missing when only terrain.png came through
                val path = u.path.orEmpty().trimStart('/')
                if (name.endsWith(".png") && !path.contains("..") && path.matches(Regex("[a-z0-9_]+(/[a-z0-9_]+)?\\.png")))
                    return runCatching { WebResourceResponse("image/png", null, assets.open("mega/$path")) }.getOrNull() ?: nf
                if (name != "mega.html" && name != "three.min.js") return nf
                return runCatching { WebResourceResponse(if (name.endsWith(".js")) "application/javascript" else "text/html", "utf-8", assets.open("mega/$name")) }.getOrNull()
            }
            override fun onPageFinished(view: WebView, url: String?) {
                if (lost) { started = true; w.animate().alpha(1f).setDuration(200).start() } else launch(id, big, 0)
            }
        }
        setContentView(w, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        immersive()
        w.loadUrl(if (lost) "https://$host/lostpath/index.html" else "https://$host/mega.html")
    }

    /** Starts the game once the page has its games ready (asked again a few times while it loads). */
    private fun launch(id: String, big: Boolean, n: Int) {
        val w = web ?: return
        if (started || n > 60) return
        val q = JSONObject.quote(id)
        val js = "(function(){try{if(typeof MINIS==='undefined'||typeof launchAAA!=='function')return 'wait';" +
            (if (big) "launchAAA($q);" else "var g=MINIS.find(function(m){return m.id===$q})||(window.MINI_OLD&&MINI_OLD[$q]);if(!g)return 'none';hubOpen(g);") + "return 'ok'}catch(e){return 'err'}})()"
        w.evaluateJavascript(js) { r ->
            when {
                r != null && r.contains("ok") -> { w.postDelayed({ started = true; w.animate().alpha(1f).setDuration(150).start() }, 80) }
                r != null && r.contains("wait") -> w.postDelayed({ launch(id, big, n + 1) }, 150)
                else -> finish()
            }
        }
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
    override fun onDestroy() { web?.let { (it.parent as? ViewGroup)?.removeView(it); it.destroy() }; web = null; super.onDestroy() }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Back leaves the game (the page closes it, which closes this window); when the page does not answer the window closes itself
        val w = web ?: run { finish(); return }
        // Lost Path: Back closes its settings or map first
        if (intent.getStringExtra("id") == "lostpath") { w.evaluateJavascript("(function(){try{return window.__back&&window.__back()?'y':'n'}catch(e){return 'n'}})()") { r -> if (r?.contains("y") != true) finish() }; return }
        w.evaluateJavascript("(function(){try{var h=document.getElementById('hubScreen');if(h&&h.classList.contains('hidden')&&typeof goHub==='function'){goHub();return 'back'}}catch(e){}return 'none'})()") { finish() }
    }
}
