package com.example.magicshop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.launch
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Sort
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ======================= ТЕМА =======================

val Bg = Color(0xFF0F0A1E)
val CardBg = Color(0xFF1A1330)
val Stroke = Color(0xFF2E2350)
val Accent = Color(0xFF8B5CF6)
val TextDim = Color(0xFF9A8FBF)
val Pink = Color(0xFFF472B6)
val AccentGradient = Brush.horizontalGradient(listOf(Color(0xFFA78BFA), Color(0xFF7C3AED)))

@Composable
fun MagicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = Bg,
            surface = CardBg,
            onBackground = Color.White,
            onSurface = Color.White
        ),
        content = content
    )
}

// данные

enum class Rarity(val label: String, val color: Color) {
    ARCANA("Arcana", Color(0xFFA3E635)),
    IMMORTAL("Immortal", Color(0xFFF59E0B)),
    MYTHICAL("Mythical", Color(0xFF60A5FA)),
    RARE("Rare", Color(0xFFC084FC))
}

data class Skin(
    val id: Int,
    val name: String,
    val hero: String,
    val rarity: Rarity,
    val price: Int,
    val oldPrice: Int? = null,
    val description: String,
    val rating: Double,
    val tint: Color,
    /** Картинка героя из макета (res/drawable-nodpi). null = заглушка со звёздочкой */
    @param:DrawableRes val image: Int? = null
)

val sampleSkins = listOf(
    Skin(1, "Клинки Пустоты", "Anti-Mage", Rarity.ARCANA, 11290, null,
        "Арканный набор клинков, оставляющий за собой фиолетовый шлейф.", 4.9, Color(0xFFA3E635),
        R.drawable.hero_antimage),
    Skin(2, "Мантия Архимага", "Invoker", Rarity.IMMORTAL, 7490, 9590,
        "Мистическая мантия и наручи, пропитанные энергией сфер. Меняет эффекты заклинаний.", 4.9, Color(0xFFF59E0B),
        R.drawable.hero_invoker),
    Skin(3, "Крылья Мести", "Vengeful Spirit", Rarity.MYTHICAL, 4200, 5100,
        "Призрачные крылья с ледяным синим свечением и парные клинки.", 4.7, Color(0xFF60A5FA),
        R.drawable.hero_vengeful),
    Skin(4, "Сфера Хроноса", "Faceless Void", Rarity.IMMORTAL, 6350, null,
        "Доспех повелителя времени и светящаяся сфера, замедляющая всё вокруг.", 4.8, Color(0xFFC084FC),
        R.drawable.hero_void),
    Skin(5, "Тень Луны", "Luna", Rarity.RARE, 1890, null,
        "Доспехи в лунных тонах и боевая пантера с серебристой бронёй.", 4.5, Color(0xFF22D3EE),
        R.drawable.hero_luna),
    Skin(6, "Пламя Феникса", "Phoenix", Rarity.ARCANA, 12900, 14500,
        "Арканный набор с огненными крыльями и шлейфом искр за каждым взмахом.", 5.0, Color(0xFFFB7185),
        R.drawable.hero_phoenix)
)

fun Int.tenge(): String = String.format(Locale.US, "%,d", this).replace(',', ' ') + " ₸"

/** 1 товар, 2 товара, 5 товаров */
fun itemsWord(n: Int): String {
    val m10 = n % 10
    val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> "товар"
        m10 in 2..4 && m100 !in 12..14 -> "товара"
        else -> "товаров"
    }
}

/** Сортировка в каталоге */
enum class SortMode(val label: String) {
    POPULAR("Популярные"),
    CHEAP("Сначала дешёвые"),
    EXPENSIVE("Сначала дорогие")
}

/** Заказ для истории покупок: items = список (id скина, количество) */
data class Order(
    val number: Int,
    val items: List<Pair<Int, Int>>,
    val total: Int,
    val method: String,
    val time: String
)

// VIEWMODEL

class ShopViewModel : ViewModel() {
    val skins = sampleSkins
    var balance by mutableStateOf(14700)
    val cart = mutableStateMapOf<Int, Int>()
    val favorites = mutableStateListOf<Int>()
    var promoApplied by mutableStateOf(false)

    /** История покупок, новые сверху */
    val orders = mutableStateListOf<Order>()
    var lastOrder by mutableStateOf<Order?>(null)
    /** Текст всплывающего уведомления внизу экрана */
    var snack by mutableStateOf<String?>(null)
    /** Фильтр вкладки «Каталог»: хранится здесь, чтобы баннер мог открыть каталог сразу с арканами */
    var catalogFilter by mutableStateOf<Rarity?>(null)

    fun skin(id: Int): Skin = skins.first { it.id == id }
    val spent: Int get() = orders.sumOf { it.total }

    val cartCount: Int get() = cart.values.sum()
    val subtotal: Int get() = cart.entries.sumOf { (id, q) -> (skins.first { it.id == id }.price) * q }
    val discount: Int get() = if (promoApplied) subtotal / 10 else 0
    val total: Int get() = subtotal - discount

    /** notify = false, когда сразу открываем корзину (уведомление закрыло бы кнопку «Оплатить») */
    fun add(id: Int, notify: Boolean = true) {
        cart[id] = (cart[id] ?: 0) + 1
        if (notify) snack = "«${skin(id).name}» в корзине"
    }
    fun inc(id: Int) { cart[id] = (cart[id] ?: 0) + 1 }
    fun dec(id: Int) {
        val q = cart[id] ?: return
        if (q <= 1) cart.remove(id) else cart[id] = q - 1
    }
    fun remove(id: Int) { cart.remove(id) }
    fun toggleFav(id: Int) { if (id in favorites) favorites.remove(id) else favorites.add(id) }

    /** Промокод для примера: MAGIC = скидка 10% */
    fun applyPromo(code: String): Boolean {
        if (code.trim().equals("MAGIC", ignoreCase = true)) { promoApplied = true; return true }
        return false
    }

    /** method: 0 = баланс, 1 = карта, 2 = QR (оплата только имитация) */
    fun pay(method: Int): Boolean {
        if (method == 0) {
            if (total > balance) return false
            balance -= total
        }
        val order = Order(
            number = 1000 + orders.size + 1,
            items = cart.entries.map { it.key to it.value },
            total = total,
            method = listOf("Баланс", "Карта", "QR")[method],
            time = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.forLanguageTag("ru")).format(Date())
        )
        orders.add(0, order)
        lastOrder = order
        cart.clear()
        promoApplied = false
        return true
    }
}

// ACTIVITY

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MagicTheme { MagicApp() } }
    }
}

// НАВИГАЦИЯ

data class Tab(val route: String, val title: String, val icon: ImageVector)

@Composable
fun MagicApp() {
    val nav = rememberNavController()
    val vm: ShopViewModel = viewModel()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val tabs = listOf(
        Tab("home", "Главная", Icons.Filled.Home),
        Tab("catalog", "Каталог", Icons.Filled.GridView),
        Tab("cart", "Корзина", Icons.Filled.ShoppingCart),
        Tab("profile", "Профиль", Icons.Filled.Person)
    )

    // всплывающее уведомление «добавлено в корзину»
    val snackHost = remember { SnackbarHostState() }
    LaunchedEffect(vm.snack) {
        val msg = vm.snack ?: return@LaunchedEffect
        snackHost.currentSnackbarData?.dismiss()
        snackHost.showSnackbar(msg, duration = SnackbarDuration.Short)
        vm.snack = null
    }

    Scaffold(
        containerColor = Bg,
        contentColor = Color.White,
        snackbarHost = {
            SnackbarHost(snackHost) {
                Snackbar(it, containerColor = Color(0xFF2A1F52), contentColor = Color.White, shape = RoundedCornerShape(14.dp))
            }
        },
        bottomBar = {
            if (route in tabs.map { it.route }) {
                NavigationBar(containerColor = Color(0xFF130E26)) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { goTab(nav, tab.route) },
                            icon = {
                                BadgedBox(badge = {
                                    if (tab.route == "cart" && vm.cartCount > 0) {
                                        Badge { Text("${vm.cartCount}") }
                                    }
                                }) { Icon(tab.icon, contentDescription = tab.title) }
                            },
                            label = { Text(tab.title, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent,
                                selectedTextColor = Accent,
                                unselectedIconColor = TextDim,
                                unselectedTextColor = TextDim,
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "login", modifier = Modifier.padding(pad)) {
            composable("login") {
                LoginScreen(onEnter = {
                    nav.navigate("home") { popUpTo("login") { inclusive = true } }
                })
            }
            composable("home") {
                ShopScreen(
                    vm, showHeader = true,
                    onSeeAll = { vm.catalogFilter = null; goTab(nav, "catalog") },
                    onBanner = { vm.catalogFilter = Rarity.ARCANA; goTab(nav, "catalog") }
                ) { nav.navigate("details/$it") }
            }
            composable("catalog") {
                ShopScreen(vm, showHeader = false) { nav.navigate("details/$it") }
            }
            composable("cart") {
                CartScreen(
                    vm,
                    onBack = { nav.popBackStack() },
                    onPaid = { nav.navigate("success") { popUpTo("cart") { inclusive = true } } }
                )
            }
            composable("success") {
                SuccessScreen(
                    vm,
                    onHome = { goTab(nav, "home") },
                    onOrders = { goTab(nav, "profile") }
                )
            }
            composable("profile") {
                ProfileScreen(
                    vm,
                    onOpen = { nav.navigate("details/$it") },
                    onLogout = { nav.navigate("login") { popUpTo(0) { inclusive = true } } }
                )
            }
            composable(
                "details/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: 1
                DetailsScreen(
                    vm = vm,
                    skin = vm.skins.first { it.id == id },
                    onBack = { nav.popBackStack() },
                    onBuy = { vm.add(id, notify = false); goTab(nav, "cart") },
                    onOpen = { nav.navigate("details/$it") }
                )
            }
        }
    }
}

fun goTab(nav: NavHostController, route: String) {
    nav.navigate(route) {
        popUpTo("home") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

// ОБЩИЕ КОМПОНЕНТЫ 

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Box(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AccentGradient)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color.White)
        }
    }
}

/** Картинка скина: герой из макета на свечении цвета редкости.
 *  Если картинки нет (skin.image == null) — заглушка со звёздочкой.
 *  zoom > 1 — крупный план (верхняя часть героя). */
@Composable
fun SkinArt(skin: Skin, modifier: Modifier = Modifier, zoom: Float = 1f) {
    Box(
        modifier.background(Brush.radialGradient(listOf(skin.tint.copy(alpha = 0.45f), Color.Transparent))),
        contentAlignment = Alignment.Center
    ) {
        if (skin.image != null) {
            Image(
                painterResource(skin.image), contentDescription = skin.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .graphicsLayer {
                        scaleX = zoom; scaleY = zoom
                        // при приближении сдвигаем вниз, чтобы в кадре было лицо и оружие
                        translationY = (zoom - 1f) * size.height / 2.2f
                    }
            )
        } else {
            Icon(
                Icons.Filled.AutoAwesome, null, tint = skin.tint,
                modifier = Modifier.fillMaxSize(0.4f)
            )
        }
    }
}

@Composable
fun RarityLabel(r: Rarity) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(r.color))
        Spacer(Modifier.width(5.dp))
        Text(r.label.uppercase(), color = r.color, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
    }
}

@Composable
fun SkinCard(
    skin: Skin,
    isFav: Boolean,
    onFav: () -> Unit,
    onAdd: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(CardBg)
            .border(1.dp, Stroke, shape)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp))) {
            SkinArt(skin, Modifier.fillMaxSize())
            // сердечко в тёмном кружке, как в макете
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0x66000000))
                    .clickable(onClick = onFav),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null,
                    tint = if (isFav) Pink else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        RarityLabel(skin.rarity)
        Text(skin.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(skin.hero, color = TextDim, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(skin.price.tenge(), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Accent).clickable(onClick = onAdd),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Add, null, tint = Color.White) }
        }
    }
}

// ЭКРАН ВХОДА

@Composable
fun LoginScreen(onEnter: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Bg)) {
        // фон-заставка с героями из макета
        Image(
            painterResource(R.drawable.bg_splash), null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x330F0A1E), Color(0x660F0A1E), Bg))))
    }
    Box(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0x991A1330))
                .border(1.dp, Color(0x55FFFFFF), shape)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Color(0x448B5CF6)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Diamond, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            Spacer(Modifier.height(16.dp))
            Text("MAGIC SHOP", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            Text("Магазин скинов для Dota 2", color = TextDim, fontSize = 14.sp)
            Spacer(Modifier.height(24.dp))
            FeatureRow(Icons.Filled.Bolt, "Моментальная доставка в Steam")
            FeatureRow(Icons.Filled.Shield, "Безопасная оплата")
            FeatureRow(Icons.Filled.Inventory2, "Более 10 000 предметов")
            Spacer(Modifier.height(24.dp))
            GradientButton("Войти через Steam", Modifier.fillMaxWidth(), Icons.AutoMirrored.Filled.Login, onEnter)
            Spacer(Modifier.height(16.dp))
            Text(
                "Продолжить без входа",
                color = TextDim,
                modifier = Modifier.clickable(onClick = onEnter).padding(8.dp)
            )
        }
        Text(
            "Продолжая, вы принимаете условия использования",
            color = TextDim, fontSize = 11.sp, textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
        )
    }
}

@Composable
fun FeatureRow(icon: ImageVector, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(Color(0x448B5CF6)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(16.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = 14.sp)
    }
}

// ГЛАВНАЯ / КАТАЛОГ

@Composable
fun ShopScreen(
    vm: ShopViewModel,
    showHeader: Boolean,
    onSeeAll: () -> Unit = {},
    onBanner: () -> Unit = {},
    onOpen: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    // на главной фильтр свой, в каталоге — из ViewModel (его выставляет баннер)
    var homeFilter by remember { mutableStateOf<Rarity?>(null) }
    val filter = if (showHeader) homeFilter else vm.catalogFilter
    val setFilter: (Rarity?) -> Unit = { if (showHeader) homeFilter = it else vm.catalogFilter = it }
    var showFilters by remember { mutableStateOf(true) }
    var sort by remember { mutableStateOf(SortMode.POPULAR) }
    var sortMenu by remember { mutableStateOf(false) }

    val list = vm.skins.filter {
        (filter == null || it.rarity == filter) &&
            (query.isBlank() || it.name.contains(query, true) || it.hero.contains(query, true))
    }.let { found ->
        when (sort) {
            SortMode.POPULAR -> found.sortedByDescending { it.rating }
            SortMode.CHEAP -> found.sortedBy { it.price }
            SortMode.EXPENSIVE -> found.sortedByDescending { it.price }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showHeader) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(AccentGradient),
                        contentAlignment = Alignment.Center
                    ) { Text("И", fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Добро пожаловать", color = TextDim, fontSize = 12.sp)
                        Text("Игрок_1707", fontWeight = FontWeight.Bold)
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardBg)
                            .border(1.dp, Stroke, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, null, tint = TextDim, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(vm.balance.tenge(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Каталог", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Поиск скинов и героев", color = TextDim) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = TextDim) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardBg,
                        unfocusedContainerColor = CardBg,
                        focusedBorderColor = Accent,
                        unfocusedBorderColor = Stroke
                    )
                )
                Spacer(Modifier.width(12.dp))
                // кнопка фильтра из макета: прячет/показывает чипсы редкости
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AccentGradient)
                        .clickable { showFilters = !showFilters },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Tune, contentDescription = "Фильтры", tint = Color.White) }
            }
        }

        if (showHeader) {
            // «Смотреть» на баннере показывает только арканы
            // «Смотреть» открывает каталог сразу с фильтром Arcana
            item(span = { GridItemSpan(maxLineSpan) }) { Banner(onBanner) }
        }

        if (showFilters) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChipItem("Все", filter == null) { setFilter(null) } }
                    items(Rarity.entries) { r ->
                        FilterChipItem(r.label, filter == r) { setFilter(r) }
                    }
                }
            }
        }

        if (showHeader) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Популярное", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        "Все →", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onSeeAll).padding(4.dp)
                    )
                }
            }
        } else {
            // в каталоге: сколько найдено и сортировка
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Найдено: ${list.size} ${itemsWord(list.size)}",
                        color = TextDim, fontSize = 13.sp, modifier = Modifier.weight(1f)
                    )
                    Box {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { sortMenu = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Sort, null, tint = Accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(sort.label, color = Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        DropdownMenu(
                            expanded = sortMenu,
                            onDismissRequest = { sortMenu = false },
                            containerColor = CardBg
                        ) {
                            SortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label, color = if (mode == sort) Accent else Color.White) },
                                    onClick = { sort = mode; sortMenu = false }
                                )
                            }
                        }
                    }
                }
            }
        }

        items(list) { skin ->
            SkinCard(
                skin = skin,
                isFav = skin.id in vm.favorites,
                onFav = { vm.toggleFav(skin.id) },
                onAdd = { vm.add(skin.id) },
                onClick = { onOpen(skin.id) }
            )
        }

        if (list.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Ничего не найдено", color = TextDim, modifier = Modifier.padding(24.dp))
            }
        }
    }
}

@Composable
fun FilterChipItem(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Accent else CardBg)
            .border(1.dp, if (selected) Accent else Stroke, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) { Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
}

@Composable
fun Banner(onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        // фон-зал, затемнение слева под текст и Anti-Mage справа, как в макете
        Image(painterResource(R.drawable.bg_hall), null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xF01E1240), Color(0xAA1E1240), Color(0x221E1240)))))
        Image(
            painterResource(R.drawable.hero_antimage), null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(150.dp).padding(top = 6.dp)
        )
        Column(Modifier.padding(18.dp)) {
            Text(
                "НЕДЕЛЯ АРКАН", color = Color(0xFFA3E635), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x33A3E635))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text("Скидки до 30%", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text("на редкие предметы", color = TextDim, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                "Смотреть", color = Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            )
        }
    }
}

// ЭКРАН ТОВАРА

@Composable
fun DetailsScreen(vm: ShopViewModel, skin: Skin, onBack: () -> Unit, onBuy: () -> Unit, onOpen: (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // карусель: свайп влево/вправо, 3 кадра — общий план на фоне зала, крупный план, герой без фона
            val pager = rememberPagerState(pageCount = { 3 })
            val scope = rememberCoroutineScope()
            Box(Modifier.fillMaxWidth().height(400.dp)) {
                HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                    Box(Modifier.fillMaxSize()) {
                        if (page == 0) {
                            Image(
                                painterResource(R.drawable.bg_hall), null,
                                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    if (page == 0) listOf(Color(0x550F0A1E), Color(0x330F0A1E), Bg)
                                    else listOf(Color(0xFF3B2273), Bg)
                                )
                            )
                        )
                        SkinArt(
                            skin,
                            Modifier.fillMaxSize().statusBarsPadding().padding(top = 40.dp, bottom = 24.dp),
                            zoom = if (page == 1) 1.6f else 1f
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RoundIcon(Icons.AutoMirrored.Filled.ArrowBack, Color.White, onBack)
                    val fav = skin.id in vm.favorites
                    RoundIcon(
                        if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        if (fav) Pink else Color.White
                    ) { vm.toggleFav(skin.id) }
                }
                // точки карусели: показывают текущий кадр, по нажатию листают
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { i ->
                        val active = pager.currentPage == i
                        Box(
                            Modifier
                                .size(if (active) 20.dp else 6.dp, 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (active) Accent else TextDim.copy(alpha = 0.6f))
                                .clickable { scope.launch { pager.animateScrollToPage(i) } }
                        )
                    }
                }
            }
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        skin.rarity.label.uppercase(), color = skin.rarity.color, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(skin.rarity.color.copy(alpha = 0.18f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val filled = (skin.rating + 0.5).toInt()
                        repeat(5) { i ->
                            Icon(
                                Icons.Filled.Star, null,
                                tint = if (i < filled) Color(0xFFFBBF24) else Stroke,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("${skin.rating}", fontSize = 13.sp, color = TextDim)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(skin.name, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("${skin.hero} · набор из 4 предметов", color = TextDim, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))

                val shape = RoundedCornerShape(16.dp)
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(CardBg).border(1.dp, Stroke, shape).padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    InfoCell("Качество", "Standard")
                    InfoCell("Обмен", "Сразу")
                    InfoCell("Доставка", "Steam Trade")
                }
                Spacer(Modifier.height(16.dp))
                Text("Описание", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(skin.description, color = TextDim, fontSize = 14.sp, lineHeight = 20.sp)

                // похожие: сначала той же редкости
                Spacer(Modifier.height(20.dp))
                Text("Похожие предметы", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                val similar = vm.skins
                    .filter { it.id != skin.id }
                    .sortedByDescending { it.rarity == skin.rarity }
                    .take(4)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(similar) { s -> MiniSkinCard(s) { onOpen(s.id) } }
                }
            }
        }
        // нижняя панель с ценой
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF130E26)).navigationBarsPadding().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                if (skin.oldPrice != null) {
                    Text(skin.oldPrice.tenge(), color = TextDim, fontSize = 12.sp, textDecoration = TextDecoration.LineThrough)
                }
                Text(skin.price.tenge(), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            }
            GradientButton("Купить", Modifier.weight(1f), Icons.Filled.ShoppingCart, onBuy)
        }
    }
}

/** Маленькая карточка для горизонтальных списков (похожие, избранное) */
@Composable
fun MiniSkinCard(skin: Skin, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(130.dp)
            .clip(shape)
            .background(CardBg)
            .border(1.dp, Stroke, shape)
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        SkinArt(skin, Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(10.dp)))
        Spacer(Modifier.height(6.dp))
        RarityLabel(skin.rarity)
        Text(skin.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(skin.price.tenge(), fontSize = 12.sp, color = TextDim)
    }
}

@Composable
fun RoundIcon(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x66000000)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = tint) }
}

@Composable
fun InfoCell(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = TextDim, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

// корзина

@Composable
fun CartScreen(vm: ShopViewModel, onBack: () -> Unit, onPaid: () -> Unit) {
    var promo by remember { mutableStateOf("") }
    var promoError by remember { mutableStateOf(false) }
    var method by remember { mutableStateOf(1) }
    var dialog by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // шапка как в макете: «назад» слева, заголовок по центру, счётчик справа
        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            val btnShape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .clip(btnShape)
                    .background(CardBg)
                    .border(1.dp, Stroke, btnShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
            Text("Корзина", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
            Text(
                "${vm.cartCount} ${itemsWord(vm.cartCount)}", color = TextDim, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        if (vm.cart.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Корзина пуста", color = TextDim)
            }
        } else {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                vm.cart.keys.toList().forEach { id ->
                    val skin = vm.skins.first { it.id == id }
                    CartItem(skin, vm.cart[id] ?: 1, { vm.dec(id) }, { vm.inc(id) }, { vm.remove(id) })
                }

                // промокод: кнопка «Применить» внутри поля, как в макете
                OutlinedTextField(
                    value = promo,
                    onValueChange = { promo = it; promoError = false },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Промокод", color = TextDim) },
                    singleLine = true,
                    isError = promoError,
                    supportingText = when {
                        promoError -> { { Text("Такого промокода нет (попробуй MAGIC)") } }
                        vm.promoApplied -> { { Text("Промокод применён: −10%", color = Color(0xFFA3E635)) } }
                        else -> null
                    },
                    trailingIcon = {
                        Text(
                            "Применить", fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF3B2A6B))
                                .clickable { promoError = !vm.applyPromo(promo) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardBg,
                        unfocusedContainerColor = CardBg,
                        focusedBorderColor = Accent,
                        unfocusedBorderColor = Stroke
                    )
                )

                // итог
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.fillMaxWidth().clip(shape).background(CardBg).border(1.dp, Stroke, shape).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SumRow("Товары (${vm.cartCount})", vm.subtotal.tenge())
                    SumRow("Скидка", "− " + vm.discount.tenge(), valueColor = Color(0xFFA3E635))
                    SumRow("Комиссия", "0 ₸")
                    HorizontalDivider(color = Stroke)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Итого", fontWeight = FontWeight.Bold)
                        Text(vm.total.tenge(), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    }
                }

                Text("Способ оплаты", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PayMethod(Icons.Filled.AccountBalanceWallet, "Баланс", vm.balance.tenge(), method == 0, Modifier.weight(1f)) { method = 0 }
                    PayMethod(Icons.Filled.CreditCard, "Карта", "Kaspi, Halyk", method == 1, Modifier.weight(1f)) { method = 1 }
                    PayMethod(Icons.Filled.QrCode, "QR", "Быстро", method == 2, Modifier.weight(1f)) { method = 2 }
                }
                Text(
                    "Предметы придут трейд-оффером в Steam за ~1 минуту",
                    color = TextDim, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
            GradientButton(
                "Оплатить ${vm.total.tenge()}",
                Modifier.fillMaxWidth().padding(16.dp)
            ) {
                if (vm.pay(method)) onPaid()
                else dialog = "Недостаточно средств на балансе. Пополни его в профиле или выбери другой способ оплаты."
            }
        }
    }

    dialog?.let { msg ->
        AlertDialog(
            onDismissRequest = { dialog = null },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("ОК", color = Accent) } },
            title = { Text("Оплата") },
            text = { Text(msg) },
            containerColor = CardBg
        )
    }
}

@Composable
fun CartItem(skin: Skin, qty: Int, onMinus: () -> Unit, onPlus: () -> Unit, onDelete: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(CardBg).border(1.dp, Stroke, shape).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkinArt(skin, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            RarityLabel(skin.rarity)
            Text(skin.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(skin.hero, color = TextDim, fontSize = 12.sp)
            Text(skin.price.tenge(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Column(horizontalAlignment = Alignment.End) {
            Icon(
                Icons.Filled.Delete, null, tint = TextDim,
                modifier = Modifier.size(20.dp).clickable(onClick = onDelete)
            )
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF241A45)).padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Remove, null, modifier = Modifier.size(18.dp).clickable(onClick = onMinus))
                Text("$qty", Modifier.padding(horizontal = 10.dp), fontWeight = FontWeight.Bold)
                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp).clickable(onClick = onPlus))
            }
        }
    }
}

@Composable
fun SumRow(label: String, value: String, valueColor: Color = Color.White) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextDim, fontSize = 14.sp)
        Text(value, color = valueColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun PayMethod(icon: ImageVector, title: String, sub: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (selected) Color(0xFF2A1F52) else CardBg)
            .border(1.5.dp, if (selected) Accent else Stroke, shape)
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(12.dp)) {
            Icon(icon, null, tint = if (selected) Accent else TextDim, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(sub, color = TextDim, fontSize = 10.sp, maxLines = 1)
        }
        // галочка у выбранного способа, как в макете
        if (selected) {
            Icon(
                Icons.Filled.CheckCircle, null, tint = Accent,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp)
            )
        }
    }
}

// успешная оплата

@Composable
fun SuccessScreen(vm: ShopViewModel, onHome: () -> Unit, onOrders: () -> Unit) {
    val order = vm.lastOrder
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(96.dp).clip(CircleShape).background(Color(0x33A3E635)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFFA3E635), modifier = Modifier.size(56.dp)) }
        Spacer(Modifier.height(20.dp))
        Text("Оплата прошла!", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Предметы придут трейд-оффером в Steam примерно через минуту",
            color = TextDim, fontSize = 14.sp, textAlign = TextAlign.Center
        )
        if (order != null) {
            Spacer(Modifier.height(24.dp))
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier.fillMaxWidth().clip(shape).background(CardBg).border(1.dp, Stroke, shape).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SumRow("Заказ", "№${order.number}")
                SumRow("Предметов", "${order.items.sumOf { it.second }}")
                SumRow("Способ оплаты", order.method)
                HorizontalDivider(color = Stroke)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Списано", fontWeight = FontWeight.Bold)
                    Text(order.total.tenge(), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        GradientButton("На главную", Modifier.fillMaxWidth(), Icons.Filled.Home, onHome)
        Spacer(Modifier.height(8.dp))
        Text(
            "Мои покупки", color = Accent, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onOrders).padding(12.dp)
        )
    }
}

// профиль

@Composable
fun ProfileScreen(vm: ShopViewModel, onOpen: (Int) -> Unit, onLogout: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        // шапка
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(AccentGradient),
                contentAlignment = Alignment.Center
            ) { Text("И", fontSize = 30.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Игрок_1707", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Steam подключён", color = Color(0xFFA3E635), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(16.dp))

        // баланс
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF4C2A8C), Color(0xFF1E1240))))
                .padding(18.dp)
        ) {
            Column {
                Text("Баланс", color = TextDim, fontSize = 13.sp)
                Text(vm.balance.tenge(), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1000, 5000, 10000).forEach { sum ->
                        Text(
                            "+ ${sum.tenge()}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.Black,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .clickable { vm.balance += sum; vm.snack = "Баланс пополнен на ${sum.tenge()}" }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // статистика
        val shape = RoundedCornerShape(16.dp)
        Row(
            Modifier.fillMaxWidth().clip(shape).background(CardBg).border(1.dp, Stroke, shape).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            InfoCell("Покупок", "${vm.orders.size}")
            InfoCell("Избранное", "${vm.favorites.size}")
            InfoCell("Потрачено", vm.spent.tenge())
        }

        // избранное
        Spacer(Modifier.height(20.dp))
        Text("Избранное", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (vm.favorites.isEmpty()) {
            Text("Нажми ♡ на карточке скина, чтобы добавить его сюда", color = TextDim, fontSize = 13.sp)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(vm.favorites.toList()) { id -> MiniSkinCard(vm.skin(id)) { onOpen(id) } }
            }
        }

        // история покупок
        Spacer(Modifier.height(20.dp))
        Text("История покупок", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (vm.orders.isEmpty()) {
            Text("Покупок пока нет", color = TextDim, fontSize = 13.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                vm.orders.forEach { order -> OrderRow(vm, order) }
            }
        }

        // выход
        Spacer(Modifier.height(24.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(1.dp, Stroke, shape)
                .clickable(onClick = onLogout)
                .padding(14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Pink, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Выйти", color = Pink, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun OrderRow(vm: ShopViewModel, order: Order) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(CardBg).border(1.dp, Stroke, shape).padding(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Заказ №${order.number}", fontWeight = FontWeight.Bold)
                Text("${order.time} · ${order.method}", color = TextDim, fontSize = 12.sp)
            }
            Text(order.total.tenge(), fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(6.dp))
        order.items.forEach { (id, qty) ->
            val s = vm.skin(id)
            Text(
                "• ${s.name} (${s.hero})" + if (qty > 1) " × $qty" else "",
                color = TextDim, fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("Доставлено в Steam", color = Color(0xFFA3E635), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
