package com.yondalog

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.rememberNavController
import com.yondalog.ui.NavRoutes
import com.yondalog.ui.screen.backup.BackupScreen
import com.yondalog.ui.screen.book.BookAddScreen
import com.yondalog.ui.screen.book.BookDetailScreen
import com.yondalog.ui.screen.book.BookDetailViewModel
import com.yondalog.ui.screen.book.BookEditScreen
import com.yondalog.ui.screen.home.HomeScreen
import com.yondalog.ui.screen.home.HomeViewModel
import com.yondalog.ui.screen.memo.MemoAddScreen
import com.yondalog.ui.screen.memo.MemoEditScreen
import com.yondalog.ui.screen.memo.MemoListScreen
import com.yondalog.ui.screen.search.SearchScreen
import com.yondalog.ui.screen.search.SearchViewModel
import com.yondalog.ui.screen.stats.StatsScreen
import com.yondalog.ui.theme.YondaLogTheme
import com.yondalog.ui.util.MarketplaceSearch
import com.yondalog.ui.util.openExternalUrl

@Composable
fun YondaLogApp(sharedText: String?) {
    YondaLogTheme {
        val navController = rememberNavController()
        val lastHandledShare = rememberSaveable { mutableStateOf<String?>(null) }

        LaunchedEffect(sharedText) {
            if (!sharedText.isNullOrBlank() && sharedText != lastHandledShare.value) {
                val encoded = Uri.encode(sharedText)
                navController.navigate("${NavRoutes.BOOK_ADD}?sourceUrl=$encoded")
                lastHandledShare.value = sharedText
            }
        }

        NavHost(navController = navController, startDestination = "${NavRoutes.HOME}?relatedMemoId={relatedMemoId}") {
            composable(
                route = "${NavRoutes.HOME}?relatedMemoId={relatedMemoId}",
                arguments = listOf(navArgument("relatedMemoId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) {
                val viewModel: HomeViewModel = hiltViewModel()
                val uiState = viewModel.uiState.collectAsStateWithLifecycle()
                HomeScreen(
                    uiState = uiState.value,
                    onQueryChange = viewModel::updateQuery,
                    onStatusChange = viewModel::updateStatus,
                    onBookClick = { id -> navController.navigate("${NavRoutes.BOOK_DETAIL}/$id") },
                    onAddBook = { navController.navigate(NavRoutes.BOOK_ADD) },
                    onQuickStatusChange = { id, status -> viewModel.updateBookStatus(id, status) },
                    onQuickAddMemo = { id -> navController.navigate("${NavRoutes.MEMO_ADD}?bookId=$id") },
                    onMemoList = { navController.navigate(NavRoutes.MEMO_LIST) },
                    onStats = { navController.navigate(NavRoutes.STATS) },
                    onSettings = { navController.navigate(NavRoutes.BACKUP) },
                    onClearRelated = viewModel::clearRelatedFilter
                )
            }
            composable(
                route = "${NavRoutes.BOOK_DETAIL}/{bookId}",
                arguments = listOf(navArgument("bookId") { type = NavType.StringType })
            ) {
                val viewModel: BookDetailViewModel = hiltViewModel()
                val uiState = viewModel.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                BookDetailScreen(
                    uiState = uiState.value,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate("${NavRoutes.BOOK_EDIT}/$id") },
                    onDelete = { viewModel.deleteBook { navController.popBackStack() } },
                    onMemoClick = { memoId -> navController.navigate("${NavRoutes.MEMO_EDIT}/$memoId") },
                    onAddMemo = { bookId -> navController.navigate("${NavRoutes.MEMO_ADD}?bookId=$bookId") },
                    onSearchMercari = {
                        uiState.value.book?.let { book ->
                            context.openExternalUrl(
                                MarketplaceSearch.mercariUrl(book),
                                preferredPackage = MarketplaceSearch.MERCARI_PACKAGE
                            )
                        }
                    },
                    onSearchAmazon = {
                        uiState.value.book?.let { book ->
                            context.openExternalUrl(MarketplaceSearch.amazonUrl(book))
                        }
                    },
                    onBooks = { navController.navigate(NavRoutes.HOME) },
                    onMemos = { navController.navigate(NavRoutes.MEMO_LIST) },
                    onStats = { navController.navigate(NavRoutes.STATS) },
                    onSettings = { navController.navigate(NavRoutes.BACKUP) }
                )
            }
            composable(
                route = "${NavRoutes.BOOK_ADD}?sourceUrl={sourceUrl}",
                arguments = listOf(navArgument("sourceUrl") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) { entry ->
                val sourceUrl = entry.arguments?.getString("sourceUrl")
                BookAddScreen(
                    initialSourceUrl = sourceUrl,
                    onBack = { navController.popBackStack() },
                    onSaved = { id ->
                        navController.navigate("${NavRoutes.BOOK_DETAIL}/$id") {
                            popUpTo(NavRoutes.HOME) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(
                route = "${NavRoutes.BOOK_EDIT}/{bookId}",
                arguments = listOf(navArgument("bookId") { type = NavType.StringType })
            ) {
                BookEditScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
            composable(
                route = "${NavRoutes.MEMO_ADD}?bookId={bookId}",
                arguments = listOf(navArgument("bookId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) {
                MemoAddScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }
            composable(
                route = "${NavRoutes.MEMO_EDIT}/{memoId}",
                arguments = listOf(navArgument("memoId") { type = NavType.StringType })
            ) { entry ->
                val memoId = entry.arguments?.getString("memoId") ?: ""
                MemoEditScreen(
                    memoId = memoId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    onDeleted = { navController.popBackStack() },
                    onShowRelatedBooks = {
                        navController.navigate("${NavRoutes.HOME}?relatedMemoId=$memoId")
                    }
                )
            }
            composable(NavRoutes.SEARCH) {
                val viewModel: SearchViewModel = hiltViewModel()
                val uiState = viewModel.uiState.collectAsStateWithLifecycle()
                val books = viewModel.books.collectAsStateWithLifecycle()
                SearchScreen(
                    uiState = uiState.value,
                    books = books.value,
                    onBack = { navController.popBackStack() },
                    onQueryChange = viewModel::updateQuery,
                    onBookFilterChange = viewModel::updateSelectedBookId
                )
            }
            composable(NavRoutes.MEMO_LIST) {
                MemoListScreen(
                    onBack = { navController.popBackStack() },
                    onMemoClick = { memoId -> navController.navigate("${NavRoutes.MEMO_EDIT}/$memoId") },
                    onBooks = { navController.navigate(NavRoutes.HOME) },
                    onStats = { navController.navigate(NavRoutes.STATS) },
                    onSettings = { navController.navigate(NavRoutes.BACKUP) }
                )
            }
            composable(NavRoutes.STATS) {
                StatsScreen(
                    onBooks = { navController.navigate(NavRoutes.HOME) },
                    onMemos = { navController.navigate(NavRoutes.MEMO_LIST) },
                    onSettings = { navController.navigate(NavRoutes.BACKUP) }
                )
            }
            composable(NavRoutes.BACKUP) {
                BackupScreen(
                    onBooks = { navController.navigate(NavRoutes.HOME) },
                    onMemos = { navController.navigate(NavRoutes.MEMO_LIST) },
                    onStats = { navController.navigate(NavRoutes.STATS) }
                )
            }
        }
    }
}
