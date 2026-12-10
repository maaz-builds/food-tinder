package com.example.foodtinder

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodtinder.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

// ─────────────────────────────────────────────────────────────────────────────
// Data models
// ─────────────────────────────────────────────────────────────────────────────

enum class FlavourTheme {
    SPICY, MILD, HEALTHY, COOL_DRINK, SWEET, HOT_DRINK, DEFAULT
}

data class FlavourColors(
    val cardBg: Color,
    val header: Color,
    val accent: Color,
    val pill: Color,
    val pillText: Color,
    val border: Color,
    val subText: Color
)

fun flavourColors(theme: FlavourTheme) = when (theme) {
    FlavourTheme.SPICY      -> FlavourColors(SpicyCard, SpicyHeader, SpicyAccent, SpicyPill, SpicyPillText, SpicyBorder, SpicyText)
    FlavourTheme.MILD       -> FlavourColors(MildCard, MildHeader, MildAccent, MildPill, MildPillText, MildBorder, MildText)
    FlavourTheme.HEALTHY    -> FlavourColors(HealthyCard, HealthyHeader, HealthyAccent, HealthyPill, HealthyPillText, HealthyBorder, HealthyText)
    FlavourTheme.COOL_DRINK -> FlavourColors(CoolCard, CoolHeader, CoolAccent, CoolPill, CoolPillText, CoolBorder, CoolText)
    FlavourTheme.SWEET      -> FlavourColors(SweetCard, SweetHeader, SweetAccent, SweetPill, SweetPillText, SweetBorder, SweetText)
    FlavourTheme.HOT_DRINK  -> FlavourColors(HotCard, HotHeader, HotAccent, HotPill, HotPillText, HotBorder, HotText)
    FlavourTheme.DEFAULT    -> FlavourColors(
        Color(0xFFF5F5F5), Color(0xFF6650A4), Color(0xFF6650A4),
        Color(0xFFEDE7F6), Color(0xFF311B92), Color(0xFFCE93D8), Color(0xFF555555)
    )
}

data class FoodItem(
    val id: Int,
    val name: String,
    val restaurant: String,
    val cuisine: String,
    val isVeg: Boolean,
    val price: Int,
    val rating: Double,
    val location: String,
    val calories: Int,
    val protein: Int,
    val menuHighlights: String,
    val imageRes: Int,
    val flavour: FlavourTheme = FlavourTheme.DEFAULT
)

enum class OrderApp(val label: String, val emoji: String, val color: Color, val bgColor: Color) {
    ZOMATO("Zomato", "🔴", Color(0xFFE23744), Color(0xFFFFF0F1)),
    SWIGGY("Swiggy", "🟠", Color(0xFFFC8019), Color(0xFFFFF4EE)),
    MAGICPIN("Magicpin", "📍", Color(0xFF9C27B0), Color(0xFFF8F0FF))
}

data class PlatformPrice(
    val app: OrderApp,
    val price: Int,
    val deliveryFee: Int,
    val eta: String
)

data class DateProfile(
    val id: Int,
    val name: String,
    val age: Int,
    val bio: String,
    val favoriteCuisine: String,
    val interestedInVenues: List<String>,
    val avatarColor: Color,
    val avatarInitials: String,
    val suggestedDishName: String
)

data class ChatMessage(
    val id: Int,
    val fromMe: Boolean,
    val text: String,
    val isDishSuggestion: Boolean = false,
    val dishEmoji: String = ""
)

// Simulated platform prices (in a real app, fetched via API)
fun getPlatformPrices(item: FoodItem): List<PlatformPrice> = listOf(
    PlatformPrice(OrderApp.ZOMATO,   item.price,        29,  "25–35 min"),
    PlatformPrice(OrderApp.SWIGGY,   item.price - 10,   49,  "20–30 min"),
    PlatformPrice(OrderApp.MAGICPIN, item.price + 15,   0,   "30–40 min")
)

private enum class Mood(val label: String) {
    COMFORT("Comfort"), HEALTHY("Healthy"), SPICY("Spicy"),
    PARTY("Party"), STREET("Street Food"), SWEET("Sweet Tooth"),
    LIGHT("Light Meal"), QUICK("Quick Bite")
}

private enum class Screen(val title: String) {
    DISCOVER("Discover"), CRAVINGS("My Cravings"), DINE_IN("Dine In")
}

private enum class Budget(val label: String, val value: Int) {
    ANY("<= Rs200", Int.MAX_VALUE),
    UNDER_200("<= Rs200", 200),
    UNDER_300("<= Rs300", 300),
    UNDER_500("<= Rs500", 500)
}

// ─────────────────────────────────────────────────────────────────────────────
// Sample data  (flavour field added)
// ─────────────────────────────────────────────────────────────────────────────

private val sampleFoodItems = listOf(
    FoodItem(1,  "Paneer Tikka Bowl",     "Urban Bites",      "North Indian",  true,  249, 4.3, "Powai",        520, 22, "Paneer tikka, mint chutney, laccha onion",  R.drawable.food_paneer_tikka_bowl,     FlavourTheme.HEALTHY),
    FoodItem(2,  "Chicken Shawarma Wrap", "Arabian Grill",    "Middle Eastern",false, 199, 4.5, "Andheri",      610, 29, "Garlic toum, fries, grilled chicken",       R.drawable.food_chicken_shawarma_wrap, FlavourTheme.MILD),
    FoodItem(3,  "Mushroom Ramen",        "Tokyo Spoon",      "Japanese",      true,  329, 4.6, "Bandra",       470, 15, "Miso broth, mushrooms, soft noodles",       R.drawable.food_mushroom_ramen,        FlavourTheme.HOT_DRINK),
    FoodItem(4,  "Peri Peri Wings",       "Wing District",    "American",      false, 289, 4.2, "Juhu",         690, 35, "Hot wings, dip, herbed fries",              R.drawable.food_peri_peri_wings,       FlavourTheme.SPICY),
    FoodItem(5,  "Veg Burrito",           "Wrap Republic",    "Mexican",       true,  229, 4.1, "Ghatkopar",    540, 17, "Beans, rice, salsa, guac",                  R.drawable.food_veg_burrito,           FlavourTheme.MILD),
    FoodItem(6,  "Butter Chicken + Naan", "Punjab Express",   "North Indian",  false, 349, 4.7, "Kurla",        760, 33, "Rich gravy, tandoori naan",                 R.drawable.food_butter_chicken_naan,   FlavourTheme.SPICY),
    FoodItem(7,  "Protein Salad Box",     "Fit Fork",         "Continental",   true,  279, 4.0, "Vikhroli",     390, 21, "Lettuce, quinoa, roasted veggies",          R.drawable.food_protein_salad_box,     FlavourTheme.HEALTHY),
    FoodItem(8,  "Spicy Korean Rice",     "Seoul Cart",       "Korean",        false, 299, 4.4, "Chembur",      580, 25, "Gochujang chicken, kimchi rice",            R.drawable.food_spicy_korean_rice,     FlavourTheme.SPICY),
    FoodItem(9,  "Margherita Pizza",      "Stone Oven Co.",   "Italian",       true,  319, 4.5, "Lower Parel",  680, 24, "Wood-fired crust, basil, mozzarella",       R.drawable.food_margherita_pizza,      FlavourTheme.MILD),
    FoodItem(10, "Pesto Pasta",           "Pasta Republic",   "Italian",       true,  289, 4.2, "Malad",        590, 18, "Basil pesto, parmesan, cherry tomato",      R.drawable.food_pesto_pasta,           FlavourTheme.HEALTHY),
    FoodItem(11, "Chicken Biryani",       "Dum House",        "North Indian",  false, 329, 4.8, "Byculla",      780, 31, "Fragrant rice, raita, salan",               R.drawable.food_chicken_biryani,       FlavourTheme.SPICY),
    FoodItem(12, "Sushi Combo",           "Nori Bar",         "Japanese",      false, 399, 4.4, "BKC",          430, 27, "Salmon maki, nigiri, wasabi",               R.drawable.food_sushi_combo,           FlavourTheme.COOL_DRINK),
    FoodItem(13, "Falafel Platter",       "Levant Kitchen",   "Middle Eastern",true,  259, 4.3, "Sion",         500, 16, "Hummus, pita, tahini, salad",               R.drawable.food_falafel_platter,       FlavourTheme.HEALTHY),
    FoodItem(14, "Tandoori Momos",        "Momo Lab",         "Tibetan",       false, 219, 4.1, "Thane",        460, 20, "Smoky mayo, onion relish",                  R.drawable.food_tandoori_momos,        FlavourTheme.SPICY),
    FoodItem(15, "Avocado Toast",         "Cafe Bloom",       "Continental",   true,  239, 4.0, "Colaba",       350, 11, "Sourdough, chili flakes, lemon",            R.drawable.food_avocado_toast,         FlavourTheme.HEALTHY),
    FoodItem(16, "Beef Burger",           "Grill Station",    "American",      false, 369, 4.6, "Worli",        820, 38, "Cheddar, caramelized onion, fries",         R.drawable.food_beef_burger,           FlavourTheme.MILD),
    FoodItem(17, "Vegan Buddha Bowl",     "Green Spoon",      "Continental",   true,  269, 4.2, "Matunga",      420, 14, "Chickpeas, quinoa, tahini drizzle",         R.drawable.food_vegan_buddha_bowl,     FlavourTheme.HEALTHY),
    FoodItem(18, "Pho Noodle Soup",       "Saigon Street",    "Vietnamese",    false, 309, 4.3, "Fort",         510, 23, "Aromatic broth, herbs, rice noodles",       R.drawable.food_pho_noodle_soup,       FlavourTheme.HOT_DRINK)
)

private val sampleDateProfiles = listOf(
    DateProfile(101, "Priya R.",  22, "Loves Italian and long conversations over coffee ☕",
        "Italian", listOf("Stone Oven Co.", "Pasta Republic", "Tokyo Spoon", "Cafe Bloom"),
        Color(0xFFE84080), "PR", "Margherita Pizza"),
    DateProfile(102, "Arjun K.",  24, "Pizza fanatic and amateur chef. Will judge your food order 🍕",
        "Italian", listOf("Stone Oven Co.", "Wing District", "Dum House"),
        Color(0xFF1A90E0), "AK", "Pesto Pasta"),
    DateProfile(103, "Sneha M.",  23, "Veg foodie exploring every cuisine Mumbai has to offer 🥗",
        "Continental", listOf("Fit Fork", "Green Spoon", "Cafe Bloom", "Levant Kitchen"),
        Color(0xFF22A855), "SM", "Vegan Buddha Bowl"),
    DateProfile(104, "Rohan D.",  25, "Ramen addict. Will pick restaurants based on broth quality 🍜",
        "Japanese", listOf("Tokyo Spoon", "Nori Bar", "Saigon Street"),
        Color(0xFFFF6B35), "RD", "Mushroom Ramen"),
    DateProfile(105, "Aisha N.",  21, "Biryani loyalist but open to trying new things 🌟",
        "North Indian", listOf("Dum House", "Punjab Express", "Urban Bites", "Arabian Grill"),
        Color(0xFFD97706), "AN", "Chicken Biryani"),
    DateProfile(106, "Karan S.",  26, "Street food philosopher. Budget eats > fine dining 🌮",
        "Mexican", listOf("Wrap Republic", "Momo Lab", "Seoul Cart", "Arabian Grill"),
        Color(0xFF9C27B0), "KS", "Veg Burrito"),
    DateProfile(107, "Meera T.",  22, "Sushi connoisseur who judges people who order California rolls 🍣",
        "Japanese", listOf("Nori Bar", "Tokyo Spoon"),
        Color(0xFF0D9488), "MT", "Sushi Combo"),
    DateProfile(108, "Dev P.",    24, "Gym rat who secretly loves butter chicken. Don't tell anyone 🍗",
        "North Indian", listOf("Punjab Express", "Urban Bites", "Dum House", "Fit Fork"),
        Color(0xFFDC2626), "DP", "Butter Chicken + Naan"),
    DateProfile(109, "Nisha B.",  23, "Korean BBQ enthusiast. Also speaks fluent spice 🌶️",
        "Korean", listOf("Seoul Cart", "Wing District", "Momo Lab"),
        Color(0xFFDB2777), "NB", "Spicy Korean Rice"),
    DateProfile(110, "Vikram A.", 25, "Peri peri is the only valid wing flavour. Non-negotiable 🔥",
        "American", listOf("Wing District", "Grill Station", "Seoul Cart"),
        Color(0xFF059669), "VA", "Peri Peri Wings"),
)

private fun profilesAtVenue(restaurantName: String) =
    sampleDateProfiles.filter { restaurantName in it.interestedInVenues }

// ─────────────────────────────────────────────────────────────────────────────
// Activity
// ─────────────────────────────────────────────────────────────────────────────

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FoodTinderTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    FoodTinderApp(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Root app composable
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodTinderApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val likedItems = remember { mutableStateListOf<FoodItem>() }
    var activeScreen by remember { mutableStateOf(Screen.DISCOVER) }
    var showVegOnly by remember { mutableStateOf(false) }
    var budget by remember { mutableStateOf(Budget.ANY) }
    var selectedCuisine by remember { mutableStateOf("All") }
    var selectedMood by remember { mutableStateOf(Mood.COMFORT) }
    var deckIndex by remember { mutableStateOf(0) }

    // Order bottom sheet state
    var orderItem by remember { mutableStateOf<FoodItem?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val cuisines = remember { listOf("All") + sampleFoodItems.map { it.cuisine }.distinct() }

    // ── Dine In state ──
    var dateVenue by remember { mutableStateOf<FoodItem?>(null) }
    var dateDeckIndex by remember { mutableStateOf(0) }
    val dateMatches = remember { mutableStateListOf<DateProfile>() }
    var activeChat by remember { mutableStateOf<DateProfile?>(null) }
    val chatHistories = remember { mutableStateMapOf<Int, MutableList<ChatMessage>>() }
    var pendingMatch by remember { mutableStateOf<DateProfile?>(null) }
    val matchSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var chatMsgCounter by remember { mutableStateOf(100) }

    val dateProfileDeck = dateVenue?.let { v ->
        profilesAtVenue(v.restaurant).filter { p -> dateMatches.none { it.id == p.id } }
    } ?: emptyList()
    val currentDateCard = dateProfileDeck.getOrNull(dateDeckIndex)
    val nextDateCard    = dateProfileDeck.getOrNull(dateDeckIndex + 1)

    val filteredDeck = buildSoftFilteredDeck(
        items = sampleFoodItems,
        showVegOnly = showVegOnly,
        budget = budget,
        selectedCuisine = selectedCuisine,
        selectedMood = selectedMood
    )
    val currentCard = filteredDeck.getOrNull(deckIndex)
    val nextCard = filteredDeck.getOrNull(deckIndex + 1)
    val hasDeck = filteredDeck.isNotEmpty()

    // Order bottom sheet
    if (orderItem != null) {
        ModalBottomSheet(
            onDismissRequest = { orderItem = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            OrderBottomSheet(
                item = orderItem!!,
                onLaunchApp = { item, app -> launchOrderApp(context, item, app) },
                onDismiss = { orderItem = null }
            )
        }
    }

    // ── Match celebration sheet ──
    if (pendingMatch != null) {
        ModalBottomSheet(
            onDismissRequest = { pendingMatch = null },
            sheetState = matchSheetState,
            containerColor = Color(0xFF1A0030)
        ) {
            MatchCelebrationSheet(
                profile = pendingMatch!!,
                onStartChat = {
                    if (!chatHistories.containsKey(pendingMatch!!.id)) {
                        chatHistories[pendingMatch!!.id] = mutableListOf(
                            ChatMessage(chatMsgCounter++, fromMe = false,
                                text = "Hey! Looks like we both want to try ${dateVenue?.restaurant} 😄 What are you thinking of ordering?")
                        )
                    }
                    activeChat = pendingMatch
                    pendingMatch = null
                },
                onDismiss = { pendingMatch = null }
            )
        }
    }

    // ── Active chat full-screen overlay ──
    if (activeChat != null) {
        val messages = chatHistories.getOrPut(activeChat!!.id) { mutableListOf() }
        ChatScreen(
            profile = activeChat!!,
            venue = dateVenue,
            messages = messages,
            likedFoodItems = likedItems,
            onSend = { text ->
                messages.add(ChatMessage(chatMsgCounter++, fromMe = true, text = text))
                chatHistories[activeChat!!.id] = messages
            },
            onSuggestDish = { dish ->
                messages.add(ChatMessage(chatMsgCounter++, fromMe = true,
                    text = "I was thinking we try the ${dish.name} here! 😍",
                    isDishSuggestion = true, dishEmoji = "🍽️"))
                chatHistories[activeChat!!.id] = messages
            },
            onBack = { activeChat = null }
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        TopHeader(totalLikes = likedItems.size, matchCount = dateMatches.size)
        Spacer(Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            Screen.entries.forEachIndexed { index, screen ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = Screen.entries.size),
                    onClick = { activeScreen = screen },
                    selected = activeScreen == screen,
                    label = { Text(screen.title) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when (activeScreen) {
            Screen.DISCOVER -> {
                FiltersSection(
                    showVegOnly = showVegOnly,
                    onVegToggle = { showVegOnly = !showVegOnly },
                    budget = budget,
                    onBudgetSelect = { budget = it; deckIndex = 0 },
                    cuisines = cuisines,
                    selectedCuisine = selectedCuisine,
                    onCuisineSelect = { selectedCuisine = it; deckIndex = 0 },
                    selectedMood = selectedMood,
                    onMoodSelect = { selectedMood = it; deckIndex = 0 }
                )
                Spacer(Modifier.height(12.dp))
                when {
                    !hasDeck -> EmptyDeck(message = "No items match these filters. Try broadening your selection.", showReset = false)
                    currentCard == null -> EmptyDeck(message = "You reached the end of your deck.", showReset = true, onReset = { deckIndex = 0 })
                    else -> StackedCardDeck(
                        currentCard = currentCard,
                        nextCard = nextCard,
                        onLike = {
                            if (likedItems.none { it.id == currentCard.id }) likedItems.add(currentCard)
                            deckIndex++
                        },
                        onDislike = { deckIndex++ },
                        onOrderClick = { orderItem = currentCard }
                    )
                }
            }
            Screen.CRAVINGS -> {
                CravingsSection(
                    likedItems = likedItems,
                    onRemove = { likedItems.remove(it) },
                    onRandomPick = { if (likedItems.isNotEmpty()) likedItems.random(Random) else null },
                    onOrderClick = { orderItem = it }
                )
            }
            Screen.DINE_IN -> {
                DateModeScreen(
                    venues = sampleFoodItems.distinctBy { it.restaurant },
                    selectedVenue = dateVenue,
                    onVenueSelect = { v -> dateVenue = v; dateDeckIndex = 0 },
                    currentDateCard = currentDateCard,
                    nextDateCard = nextDateCard,
                    dateMatches = dateMatches,
                    onLikeProfile = { profile ->
                        val mutualMatch = Random.nextFloat() < 0.6f
                        if (mutualMatch) { dateMatches.add(profile); pendingMatch = profile }
                        dateDeckIndex++
                    },
                    onSkipProfile = { dateDeckIndex++ },
                    onOpenChat = { profile ->
                        if (!chatHistories.containsKey(profile.id)) {
                            chatHistories[profile.id] = mutableListOf(
                                ChatMessage(chatMsgCounter++, fromMe = false,
                                    text = "Hey! Can't wait to try ${dateVenue?.restaurant} 🍽️")
                            )
                        }
                        activeChat = profile
                    },
                    onResetDeck = { dateDeckIndex = 0 }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Order bottom sheet
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun OrderBottomSheet(
    item: FoodItem,
    onLaunchApp: (FoodItem, OrderApp) -> Unit,
    onDismiss: () -> Unit
) {
    val fc = flavourColors(item.flavour)
    val prices = remember(item.id) { getPlatformPrices(item) }
    var selectedApp by remember { mutableStateOf(OrderApp.ZOMATO) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
    ) {
        // Handle indicator
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
        ) { Surface(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.fillMaxSize()) {} }

        Spacer(Modifier.height(16.dp))

        // Title row
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(fc.cardBg)
            ) {
                Image(
                    painter = painterResource(item.imageRes),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${item.restaurant} · ${item.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Choose a platform", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))

        // Platform price cards
        prices.forEach { pp ->
            val isSelected = selectedApp == pp.app
            val total = pp.price + pp.deliveryFee
            Card(
                onClick = { selectedApp = pp.app },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                border = if (isSelected)
                    androidx.compose.foundation.BorderStroke(2.dp, pp.app.color)
                else
                    androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) pp.app.bgColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pp.app.emoji, fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pp.app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                            color = if (isSelected) pp.app.color else MaterialTheme.colorScheme.onSurface)
                        Text(
                            buildString {
                                append("Item Rs${pp.price}")
                                if (pp.deliveryFee > 0) append(" + Rs${pp.deliveryFee} delivery")
                                else append(" · Free delivery")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Rs $total", style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) pp.app.color else MaterialTheme.colorScheme.onSurface)
                        Text(pp.eta, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Open app button
        Button(
            onClick = { onLaunchApp(item, selectedApp) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = selectedApp.color)
        ) {
            Text("${selectedApp.emoji}  Open in ${selectedApp.label}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Deep-link launcher
// ─────────────────────────────────────────────────────────────────────────────

fun launchOrderApp(context: Context, item: FoodItem, app: OrderApp) {
    val query = "${item.name} ${item.restaurant}".replace(" ", "+")
    val deepLink = when (app) {
        OrderApp.ZOMATO   -> "zomato://search?q=$query"
        OrderApp.SWIGGY   -> "swiggy://search?q=$query"
        OrderApp.MAGICPIN -> "https://www.magicpin.in/search?q=$query"
    }
    val fallback = "https://www.zomato.com/search?q=$query"
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink))
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
    } else {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallback)))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Top header
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TopHeader(totalLikes: Int, matchCount: Int = 0) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Food Tinder", style = MaterialTheme.typography.headlineSmall)
                Text("Swipe less, decide faster", style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(onClick = {}, label = { Text("❤ $totalLikes") })
                if (matchCount > 0)
                    AssistChip(onClick = {}, label = { Text("💜 $matchCount") })
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Filters
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FiltersSection(
    showVegOnly: Boolean,
    onVegToggle: () -> Unit,
    budget: Budget,
    onBudgetSelect: (Budget) -> Unit,
    cuisines: List<String>,
    selectedCuisine: String,
    onCuisineSelect: (String) -> Unit,
    selectedMood: Mood,
    onMoodSelect: (Mood) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Filters", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = showVegOnly, onClick = onVegToggle, label = { Text("Veg only") })
                }
                items(Budget.entries) { option ->
                    FilterChip(selected = budget == option, onClick = { onBudgetSelect(option) }, label = { Text(option.label) })
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cuisines) { cuisine ->
                    FilterChip(selected = selectedCuisine == cuisine, onClick = { onCuisineSelect(cuisine) }, label = { Text(cuisine) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Mood vibes", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Mood.entries) { mood ->
                    FilterChip(selected = selectedMood == mood, onClick = { onMoodSelect(mood) }, label = { Text(mood.label) })
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Stacked card deck
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun StackedCardDeck(
    currentCard: FoodItem,
    nextCard: FoodItem?,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onOrderClick: () -> Unit
) {
    var dragProgress by remember { mutableStateOf(0f) }
    val depth = (abs(dragProgress) / 220f).coerceIn(0f, 1f)
    val nextFc = nextCard?.let { flavourColors(it.flavour) }

    // Hands-free swipe sensor
    TiltToSwipeEffect(
        onSwipeLeft = onDislike,
        onSwipeRight = onLike
    )

    Box {
        if (nextCard != null && nextFc != null) {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = nextFc.cardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (12f - depth * 10f).dp)
                    .padding(horizontal = 8.dp)
                    .graphicsLayer {
                        scaleX = 0.93f + depth * 0.07f
                        scaleY = 0.93f + depth * 0.07f
                        alpha = 0.72f + depth * 0.28f
                    }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    FoodImage(imageRes = nextCard.imageRes, name = nextCard.name,
                        modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)))
                    Spacer(Modifier.height(8.dp))
                    Text("Up next: ${nextCard.name}", style = MaterialTheme.typography.titleMedium, color = nextFc.subText)
                    Text("${nextCard.restaurant} · ${nextCard.cuisine}", style = MaterialTheme.typography.bodySmall, color = nextFc.subText)
                }
            }
        }

        SwipeCard(
            item = currentCard,
            onLike = onLike,
            onDislike = onDislike,
            onOrderClick = onOrderClick,
            onDragProgressChanged = { dragProgress = it }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Swipe card  (tilt + colour overlay + LIKE/SKIP stamp + spring bounce)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SwipeCard(
    item: FoodItem,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onOrderClick: () -> Unit,
    onDragProgressChanged: (Float) -> Unit = {}
) {
    val fc = flavourColors(item.flavour)
    val offsetX = remember { Animatable(0f) }
    val swipeThreshold = 220f
    val scope = rememberCoroutineScope()

    // Derived values for micro-interactions
    val rotation = (offsetX.value / 20f).coerceIn(-15f, 15f)
    val likeAlpha = (offsetX.value / swipeThreshold).coerceIn(0f, 1f)
    val skipAlpha = (-offsetX.value / swipeThreshold).coerceIn(0f, 1f)
    val showLikeStamp = offsetX.value > 50f
    val showSkipStamp = offsetX.value < -50f

    Box(modifier = Modifier.fillMaxWidth()) {
        ElevatedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = fc.cardBg),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .graphicsLayer { rotationZ = rotation }
                .pointerInput(item.id) {
                    detectDragGestures(
                        onDrag = { _, dragAmount ->
                            scope.launch {
                                val updated = offsetX.value + dragAmount.x
                                offsetX.snapTo(updated)
                                onDragProgressChanged(updated)
                            }
                        },
                        onDragEnd = {
                            when {
                                offsetX.value > swipeThreshold -> scope.launch {
                                    offsetX.animateTo(1000f, tween(300))
                                    onLike()
                                    offsetX.snapTo(0f)
                                    onDragProgressChanged(0f)
                                }
                                offsetX.value < -swipeThreshold -> scope.launch {
                                    offsetX.animateTo(-1000f, tween(300))
                                    onDislike()
                                    offsetX.snapTo(0f)
                                    onDragProgressChanged(0f)
                                }
                                else -> scope.launch {
                                    // Spring bounce-back
                                    offsetX.animateTo(0f, spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ))
                                    onDragProgressChanged(0f)
                                }
                            }
                        }
                    )
                }
        ) {
            Box {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Food image
                    FoodImage(
                        imageRes = item.imageRes,
                        name = item.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(12.dp))

                    // Name + veg pill
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.name, style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                            color = fc.subText.copy(alpha = 1f).let { MaterialTheme.colorScheme.onSurface })
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = fc.pill
                        ) {
                            Text(
                                if (item.isVeg) "🟢 Veg" else "🔴 Non-veg",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = fc.pillText
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("${item.restaurant} · ${item.cuisine}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = fc.subText)
                    Spacer(Modifier.height(4.dp))

                    // Price + rating row
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(20.dp), color = fc.pill) {
                            Text("Rs ${item.price}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = fc.accent)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("★ ${item.rating}  ·  ${item.location}",
                            style = MaterialTheme.typography.bodySmall,
                            color = fc.subText)
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(item.menuHighlights, style = MaterialTheme.typography.bodySmall, color = fc.subText)
                    Text("${item.calories} kcal · ${item.protein}g protein",
                        style = MaterialTheme.typography.bodySmall, color = fc.subText)

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = fc.border)
                    Spacer(Modifier.height(10.dp))

                    // Action row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Skip button
                        Button(
                            onClick = onDislike,
                            shape = CircleShape,
                            modifier = Modifier.size(56.dp),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                        ) { Text("✕", fontSize = 20.sp, color = Color.White) }

                        // Order button (centre)
                        Button(
                            onClick = onOrderClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = fc.header)
                        ) {
                            Text("Order", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }

                        // Like button
                        Button(
                            onClick = onLike,
                            shape = CircleShape,
                            modifier = Modifier.size(56.dp),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
                        ) { Text("♥", fontSize = 20.sp, color = Color.White) }
                    }
                }

                // Green overlay (like)
                if (likeAlpha > 0f) {
                    Box(modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF22C55E).copy(alpha = likeAlpha * 0.35f)))
                }
                // Red overlay (skip)
                if (skipAlpha > 0f) {
                    Box(modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFEF4444).copy(alpha = skipAlpha * 0.35f)))
                }
            }
        }

        // LIKE stamp
        if (showLikeStamp) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(20.dp)
                    .rotate(-20f)
                    .border(3.dp, Color(0xFF22C55E), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("LIKE", color = Color(0xFF22C55E),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold)
            }
        }

        // SKIP stamp
        if (showSkipStamp) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
                    .rotate(20f)
                    .border(3.dp, Color(0xFFEF4444), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("SKIP", color = Color(0xFFEF4444),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Cravings screen
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CravingsSection(
    likedItems: List<FoodItem>,
    onRemove: (FoodItem) -> Unit,
    onRandomPick: () -> FoodItem?,
    onOrderClick: (FoodItem) -> Unit
) {
    var randomPick by remember { mutableStateOf<FoodItem?>(null) }
    if (likedItems.isEmpty()) {
        EmptyDeck(message = "No cravings yet. Swipe right on items you like.", showReset = false)
        return
    }

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Randomizer", style = MaterialTheme.typography.titleMedium)
                Text("Let the app decide in one tap")
            }
            Button(onClick = { randomPick = onRandomPick() }) { Text("Pick") }
        }
    }

    randomPick?.let { picked ->
        Spacer(Modifier.height(8.dp))
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = flavourColors(picked.flavour).cardBg)
        ) {
            Text("Tonight's pick: ${picked.name} from ${picked.restaurant}",
                modifier = Modifier.padding(12.dp),
                color = flavourColors(picked.flavour).subText)
        }
    }

    Spacer(Modifier.height(12.dp))
    HorizontalDivider()
    Spacer(Modifier.height(8.dp))
    Text("Saved items", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(likedItems, key = { it.id }) { item ->
            val fc = flavourColors(item.flavour)
            ElevatedCard(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = fc.cardBg)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(item.imageRes),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${item.restaurant} · Rs${item.price}",
                            style = MaterialTheme.typography.bodySmall, color = fc.subText)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Button(
                            onClick = { onOrderClick(item) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = fc.header),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) { Text("Order", color = Color.White, fontSize = 12.sp) }
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { onRemove(item) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text("Remove", fontSize = 12.sp, color = fc.subText) }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Empty deck
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun EmptyDeck(message: String, showReset: Boolean, onReset: () -> Unit = {}) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(message)
            if (showReset) {
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onReset) { Text("Restart deck") }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Food image
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FoodImage(
    @DrawableRes imageRes: Int,
    name: String,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(imageRes),
        contentDescription = name,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Dine In — main screen
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DateModeScreen(
    venues: List<FoodItem>,
    selectedVenue: FoodItem?,
    onVenueSelect: (FoodItem) -> Unit,
    currentDateCard: DateProfile?,
    nextDateCard: DateProfile?,
    dateMatches: List<DateProfile>,
    onLikeProfile: (DateProfile) -> Unit,
    onSkipProfile: () -> Unit,
    onOpenChat: (DateProfile) -> Unit,
    onResetDeck: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2D0B3A))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🍽️", fontSize = 22.sp)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Dine In", style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFE9D5FF), fontWeight = FontWeight.SemiBold)
                    Text("Pick a restaurant, find someone to dine with",
                        style = MaterialTheme.typography.bodySmall, color = Color(0xFFB794F4))
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Choose a spot", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(venues) { venue ->
                val isSelected = selectedVenue?.id == venue.id
                val count = profilesAtVenue(venue.restaurant).size
                FilterChip(
                    selected = isSelected,
                    onClick = { onVenueSelect(venue) },
                    label = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(venue.restaurant, maxLines = 1, fontSize = 12.sp)
                            Text("$count people", fontSize = 10.sp,
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (selectedVenue == null) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E30))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🍽️", fontSize = 40.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("Pick a restaurant above to see\nwho wants to dine there",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB794F4))
                }
            }
            return
        }

        if (dateMatches.isNotEmpty()) {
            Text("Your matches", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(dateMatches) { match ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(60.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp).clip(CircleShape)
                                .background(match.avatarColor)
                                .border(2.dp, Color(0xFFE9D5FF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(match.avatarInitials, color = Color.White,
                                fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(match.name.split(" ").first(), fontSize = 11.sp, maxLines = 1,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface)
                        TextButton(
                            onClick = { onOpenChat(match) },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                            modifier = Modifier.height(24.dp)
                        ) { Text("Chat", fontSize = 10.sp, color = Color(0xFFC084FC)) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
        }

        val venueCount = profilesAtVenue(selectedVenue.restaurant).size
        Text("$venueCount people open to dining at ${selectedVenue.restaurant}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))

        when {
            venueCount == 0 -> Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E30))
            ) {
                Text("No one here yet. Be the first! 👀",
                    modifier = Modifier.padding(16.dp), color = Color(0xFFB794F4))
            }
            currentDateCard == null -> EmptyDeck(
                "You've seen everyone at ${selectedVenue.restaurant}.", true, onResetDeck)
            else -> DateStackedDeck(
                currentCard = currentDateCard,
                nextCard = nextDateCard,
                onLike = { onLikeProfile(currentDateCard) },
                onSkip = onSkipProfile
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Dine In — stacked deck
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DateStackedDeck(
    currentCard: DateProfile,
    nextCard: DateProfile?,
    onLike: () -> Unit,
    onSkip: () -> Unit
) {
    var dragProgress by remember { mutableStateOf(0f) }
    val depth = (abs(dragProgress) / 220f).coerceIn(0f, 1f)

    Box {
        if (nextCard != null) {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Color(0xFF1E1E30)),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (12f - depth * 10f).dp)
                    .padding(horizontal = 8.dp)
                    .graphicsLayer {
                        scaleX = 0.93f + depth * 0.07f
                        scaleY = 0.93f + depth * 0.07f
                        alpha  = 0.72f + depth * 0.28f
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(nextCard.avatarColor),
                        contentAlignment = Alignment.Center
                    ) { Text(nextCard.avatarInitials, color = Color.White, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Up next: ${nextCard.name}",
                            style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE9D5FF))
                        Text("Loves ${nextCard.favoriteCuisine}",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFFB794F4))
                    }
                }
            }
        }
        DateSwipeCard(currentCard, onLike, onSkip) { dragProgress = it }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Dine In — swipe card
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DateSwipeCard(
    profile: DateProfile,
    onLike: () -> Unit,
    onSkip: () -> Unit,
    onDragProgressChanged: (Float) -> Unit = {}
) {
    val offsetX = remember { Animatable(0f) }
    val swipeThreshold = 220f
    val scope = rememberCoroutineScope()
    val rotation  = (offsetX.value / 20f).coerceIn(-15f, 15f)
    val likeAlpha = (offsetX.value / swipeThreshold).coerceIn(0f, 1f)
    val skipAlpha = (-offsetX.value / swipeThreshold).coerceIn(0f, 1f)

    Box {
        ElevatedCard(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = Color(0xFF1E1E30)),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .graphicsLayer { rotationZ = rotation }
                .pointerInput(profile.id) {
                    detectDragGestures(
                        onDrag = { _, dragAmount ->
                            scope.launch {
                                val upd = offsetX.value + dragAmount.x
                                offsetX.snapTo(upd)
                                onDragProgressChanged(upd)
                            }
                        },
                        onDragEnd = {
                            when {
                                offsetX.value > swipeThreshold -> scope.launch {
                                    offsetX.animateTo(1000f, tween(300))
                                    onLike(); offsetX.snapTo(0f); onDragProgressChanged(0f)
                                }
                                offsetX.value < -swipeThreshold -> scope.launch {
                                    offsetX.animateTo(-1000f, tween(300))
                                    onSkip(); offsetX.snapTo(0f); onDragProgressChanged(0f)
                                }
                                else -> scope.launch {
                                    offsetX.animateTo(0f, spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ))
                                    onDragProgressChanged(0f)
                                }
                            }
                        }
                    )
                }
        ) {
            Box {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(72.dp).clip(CircleShape)
                                .background(profile.avatarColor)
                                .border(3.dp, Color(0xFFE9D5FF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(profile.avatarInitials, color = Color.White,
                                fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("${profile.name}, ${profile.age}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold, color = Color(0xFFE9D5FF))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = profile.avatarColor.copy(alpha = 0.2f)
                            ) {
                                Text("Loves ${profile.favoriteCuisine}",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = profile.avatarColor)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(profile.bio, style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFDDD6FE))

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = Color(0xFF3D2060))
                    Spacer(Modifier.height(12.dp))

                    Text("Also wants to try", style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF9F7AEA))
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(profile.interestedInVenues.take(4)) { venue ->
                            Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFF2D1B69)) {
                                Text("📍 $venue",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFDDD6FE))
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = profile.avatarColor.copy(alpha = 0.15f))
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("🍽️", fontSize = 18.sp)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Would suggest on a dine in",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9F7AEA))
                                Text(profile.suggestedDishName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium, color = Color(0xFFE9D5FF))
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(onClick = onSkip, shape = CircleShape,
                            modifier = Modifier.size(60.dp), contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3D0D0D))
                        ) { Text("✕", fontSize = 22.sp, color = Color(0xFFFF5C5C)) }

                        Text("← skip   like →", fontSize = 11.sp, color = Color(0xFF7C5DBF))

                        Button(onClick = onLike, shape = CircleShape,
                            modifier = Modifier.size(60.dp), contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D2D1A))
                        ) { Text("💜", fontSize = 22.sp) }
                    }
                }

                if (likeAlpha > 0f) Box(Modifier.matchParentSize().clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFC084FC).copy(alpha = likeAlpha * 0.3f)))
                if (skipAlpha > 0f) Box(Modifier.matchParentSize().clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFEF4444).copy(alpha = skipAlpha * 0.3f)))
            }
        }

        if (offsetX.value > 50f) Box(
            Modifier.align(Alignment.TopStart).padding(20.dp).rotate(-20f)
                .border(3.dp, Color(0xFFC084FC), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) { Text("LIKE", color = Color(0xFFC084FC), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold) }

        if (offsetX.value < -50f) Box(
            Modifier.align(Alignment.TopEnd).padding(20.dp).rotate(20f)
                .border(3.dp, Color(0xFFFF5C5C), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) { Text("NOPE", color = Color(0xFFFF5C5C), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold) }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Dine In — match celebration sheet
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MatchCelebrationSheet(
    profile: DateProfile,
    onStartChat: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("💘", fontSize = 52.sp)
        Spacer(Modifier.height(12.dp))
        Text("It's a Match!", style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold, color = Color(0xFFE9D5FF))
        Spacer(Modifier.height(6.dp))
        Text("You and ${profile.name} both want to dine together!",
            style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB794F4),
            textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = profile.avatarColor.copy(alpha = 0.2f)) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(profile.avatarColor),
                    contentAlignment = Alignment.Center
                ) { Text(profile.avatarInitials, color = Color.White, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("${profile.name}, ${profile.age}", color = Color(0xFFE9D5FF),
                        fontWeight = FontWeight.SemiBold)
                    Text("Suggested: ${profile.suggestedDishName}", fontSize = 11.sp,
                        color = Color(0xFFB794F4))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onStartChat,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC084FC))
        ) { Text("💬  Start chatting", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White) }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Keep swiping", color = Color(0xFF9F7AEA))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Dine In — chat screen
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ChatScreen(
    profile: DateProfile,
    venue: FoodItem?,
    messages: List<ChatMessage>,
    likedFoodItems: List<FoodItem>,
    onSend: (String) -> Unit,
    onSuggestDish: (FoodItem) -> Unit,
    onBack: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showDishPicker by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F1A))) {
        // Top bar
        Surface(color = Color(0xFF1A0030)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Text("←", fontSize = 20.sp, color = Color(0xFFE9D5FF))
                }
                Box(Modifier.size(38.dp).clip(CircleShape).background(profile.avatarColor),
                    contentAlignment = Alignment.Center
                ) { Text(profile.avatarInitials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${profile.name}, ${profile.age}",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFFE9D5FF), fontWeight = FontWeight.SemiBold)
                    venue?.let { Text("📍 ${it.restaurant}", fontSize = 11.sp, color = Color(0xFFB794F4)) }
                }
                Surface(shape = RoundedCornerShape(20.dp), color = profile.avatarColor.copy(alpha = 0.25f)) {
                    Text("Matched 💜",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp, color = profile.avatarColor)
                }
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(messages) { msg -> ChatBubble(message = msg, profile = profile) }
        }

        // Dish picker
        AnimatedVisibility(visible = showDishPicker, enter = fadeIn() + scaleIn(), exit = fadeOut()) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E30))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Suggest a dish", style = MaterialTheme.typography.labelLarge, color = Color(0xFFB794F4))
                    Spacer(Modifier.height(8.dp))
                    val dishSource = if (likedFoodItems.isNotEmpty()) likedFoodItems else sampleFoodItems.take(6)
                    dishSource.take(8).forEach { dish ->
                        TextButton(
                            onClick = { onSuggestDish(dish); showDishPicker = false },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("🍽️ ${dish.name} — ${dish.restaurant}", fontSize = 13.sp, color = Color(0xFFE9D5FF))
                            }
                        }
                    }
                }
            }
        }

        // Input row
        Surface(color = Color(0xFF1A0030)) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { showDishPicker = !showDishPicker },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showDishPicker) Color(0xFFC084FC) else Color(0xFF2D1B69))
                ) { Text("🍽️", fontSize = 16.sp) }
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = inputText, onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message…", color = Color(0xFF7C5DBF)) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFC084FC),
                        unfocusedBorderColor = Color(0xFF3D2060),
                        focusedTextColor = Color(0xFFE9D5FF),
                        unfocusedTextColor = Color(0xFFE9D5FF),
                        cursorColor = Color(0xFFC084FC)
                    ),
                    maxLines = 3
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val text = inputText.trim()
                        if (text.isNotBlank()) { onSend(text); inputText = "" }
                    },
                    shape = CircleShape, modifier = Modifier.size(48.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC084FC))
                ) { Text("↑", fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage, profile: DateProfile) {
    val isMe = message.fromMe
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMe) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(profile.avatarColor),
                contentAlignment = Alignment.Center
            ) { Text(profile.avatarInitials, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(6.dp))
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp, topEnd = 16.dp,
                bottomStart = if (isMe) 16.dp else 4.dp,
                bottomEnd   = if (isMe) 4.dp  else 16.dp
            ),
            color = when {
                isMe && message.isDishSuggestion -> Color(0xFF2D1B69)
                isMe -> Color(0xFFC084FC)
                else -> Color(0xFF1E1E30)
            },
            modifier = Modifier.widthIn(max = 260.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (message.isDishSuggestion) {
                    Text("${message.dishEmoji} Dish suggestion", fontSize = 10.sp,
                        color = Color(0xFFB794F4), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                }
                Text(message.text, style = MaterialTheme.typography.bodyMedium,
                    color = if (isMe) Color.White else Color(0xFFE9D5FF))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Filtering logic (unchanged)
// ─────────────────────────────────────────────────────────────────────────────

private fun moodMatches(item: FoodItem, mood: Mood) = when (mood) {
    Mood.COMFORT -> item.cuisine in listOf("North Indian", "American", "Mexican", "Italian")
    Mood.HEALTHY -> item.calories <= 620
    Mood.SPICY   -> item.name.contains("Peri", true) || item.name.contains("Spicy", true) || item.cuisine.contains("Korean", true)
    Mood.PARTY   -> item.rating >= 4.0
    Mood.STREET  -> item.price <= 300
    Mood.SWEET   -> item.name.contains("Toast", true) || item.name.contains("Bowl", true)
    Mood.LIGHT   -> item.calories <= 520
    Mood.QUICK   -> item.price <= 320
}

private fun buildSoftFilteredDeck(
    items: List<FoodItem>,
    showVegOnly: Boolean,
    budget: Budget,
    selectedCuisine: String,
    selectedMood: Mood
): List<FoodItem> {
    fun baseCheck(item: FoodItem, maxPrice: Int) = (!showVegOnly || item.isVeg) && item.price <= maxPrice
    val strict = items.filter { baseCheck(it, budget.value) && (selectedCuisine == "All" || it.cuisine == selectedCuisine) && moodMatches(it, selectedMood) }
    if (strict.size >= 5) return strict
    val medium = items.filter { baseCheck(it, budget.value) && (selectedCuisine == "All" || it.cuisine == selectedCuisine) }.sortedByDescending { moodMatches(it, selectedMood) }
    if (medium.size >= 5) return medium
    val expandedBudget = if (budget == Budget.ANY) Int.MAX_VALUE else budget.value + 120
    val relaxed = items.filter { baseCheck(it, expandedBudget) && (selectedCuisine == "All" || it.cuisine == selectedCuisine || moodMatches(it, selectedMood)) }
    return if (relaxed.isNotEmpty()) relaxed else items.filter { !showVegOnly || it.isVeg }
}

// ─────────────────────────────────────────────────────────────────────────────
// Tilt to Swipe Effect
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TiltToSwipeEffect(
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    tiltThreshold: Float = 4.5f,
    cooldownMs: Long = 1000L
) {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val gravitySensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY) }
    
    var lastTriggerTime by remember { mutableLongStateOf(0L) }

    // Crucial fix: Ensures the sensor always targets the current card on top of the deck
    val currentOnSwipeLeft by rememberUpdatedState(onSwipeLeft)
    val currentOnSwipeRight by rememberUpdatedState(onSwipeRight)

    DisposableEffect(sensorManager, gravitySensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                
                val x = event.values[0] 
                val currentTime = System.currentTimeMillis()

                if (currentTime - lastTriggerTime > cooldownMs) {
                    // Mapped correctly: Positive X = Tilt Left, Negative X = Tilt Right
                    if (x > tiltThreshold) {
                        currentOnSwipeLeft()
                        lastTriggerTime = currentTime
                    } else if (x < -tiltThreshold) {
                        currentOnSwipeRight()
                        lastTriggerTime = currentTime
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                // Not needed for this use case
            }
        }

        sensorManager.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_UI)

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Preview
// ─────────────────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
fun FoodTinderPreview() {
    FoodTinderTheme {
        FoodTinderApp()
    }
}
