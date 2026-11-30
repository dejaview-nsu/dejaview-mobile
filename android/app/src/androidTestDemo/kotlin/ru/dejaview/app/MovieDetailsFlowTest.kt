package ru.dejaview.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class MovieDetailsFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun startAsGuest() {
        runBlocking {
            compose.activity.sessions.controller
                .logout()
        }
    }

    @Test
    fun guestCanOpenFromResultsAndReturnToTheSameResults() {
        search()
        click(TITLE)
        await(METADATA)
        compose.captureMovieDesign("card")
        compose.onNodeWithText("О фильме").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("В ролях").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Создатели").performScrollTo().assertIsDisplayed()
        compose.onNode(hasScrollAction() and hasAnyDescendant(hasText("О фильме"))).performSemanticsAction(SemanticsActions.ScrollBy) {
            it(0f, with(compose.density) { 420.dp.toPx() })
        }
        awaitDescription("В список")
        compose.captureMovieDesign("credits")
        back()
        compose.onNodeWithText(TITLE).assertIsDisplayed()
    }

    @Test
    fun opensTheFilmFromAccountHistoryAndReturnsToHistory() {
        click("Войти")
        login()
        awaitDescription("История поиска")
        search()
        back()
        back()
        click("Профиль")
        click("История поиска")
        await(TITLE)
        compose
            .onAllNodesWithText(TITLE)
            .onFirst()
            .performScrollTo()
            .performClick()
        await(METADATA)
        back()
        compose.onAllNodesWithText(TITLE).onFirst().assertIsDisplayed()
    }

    @Test
    fun cancelsThePendingMembershipThenSavesAndRemovesTheExactGuestScore() {
        search()
        click(TITLE)
        awaitDescription("Оценить")
        click("Просмотрено")
        compose.captureMovieDesign("guest")
        click("Войти")
        await("С возвращением")
        back()
        awaitDescription("Оценить")
        compose.onNodeWithContentDescription("Оценить").performClick()
        compose.onNodeWithContentDescription("9 из 10").performClick()
        compose.captureMovieDesign("rating")
        compose.onNodeWithText("Сохранить оценку").performScrollTo().performClick()
        compose.onNodeWithText("Войти").performScrollTo().performClick()
        login()
        awaitDescription("Ваша оценка 9 из 10")
        compose.onNodeWithText("Просмотрено").assertIsNotSelected()
        compose.onNodeWithContentDescription("Ваша оценка 9 из 10").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Изменить").performScrollTo().performClick()
        compose.captureMovieDesign("rating-edit")
        compose.onNodeWithText("Удалить оценку").performScrollTo().performClick()
        await("Вы ещё не оценили фильм")
        compose.onNodeWithText("Вы ещё не оценили фильм").assertIsDisplayed()
        back()
        compose.onNodeWithText(TITLE).assertIsDisplayed()
    }

    private fun login() {
        compose.onNodeWithContentDescription("Почта или имя пользователя").performTextInput("viewer")
        compose.onNodeWithContentDescription("Пароль").performTextInput("x")
        click("Войти")
    }

    @Test
    fun opensTheReviewListAndEditorFromTheFilm() {
        search()
        click(TITLE)
        await("Все отзывы")
        compose.onNodeWithText("Все отзывы").performScrollTo().performClick()
        await("Отзывы · $TITLE")
        compose.captureMovieDesign("reviews")
        val sortLabelLayout = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Сначала лучшие").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(sortLabelLayout) }
        assertTrue(sortLabelLayout.single().lineCount <= 2)
        click("Сортировка")
        click("Сначала новые")
        await("Тихая фантастика про первый контакт")
        back()
        compose.onNodeWithText("Написать").performScrollTo().performClick()
        await("Отзыв · $TITLE")
        compose.onNodeWithContentDescription("Текст отзыва").performScrollTo().assertIsDisplayed()
        compose.captureMovieDesign("editor")
    }

    @Test
    fun signedInViewerPublishesEditsAndDeletesAReview() {
        click("Войти")
        login()
        awaitDescription("История поиска")
        search()
        click(TITLE)
        await("Написать")
        compose.onNodeWithText("Написать").performScrollTo().performClick()
        val publish = compose.onNodeWithText("Опубликовать")
        publish.assertIsNotEnabled()
        compose.captureMovieDesign("editor-auth")
        compose.onNodeWithText("Рекомендую").performScrollTo().performClick()
        val headline = compose.onNodeWithContentDescription("Заголовок · необязательно")
        headline.performScrollTo().performTextInput("Тестовый отзыв")
        compose.onNodeWithContentDescription("Текст отзыва").performScrollTo().performTextInput("Тестовое описание фильма. ".repeat(14))
        publish.assertIsEnabled().performClick()
        await("Ваш отзыв")
        compose.captureMovieDesign("reviews-auth")
        compose.onNodeWithText("Тестовый отзыв").assertIsDisplayed()

        click("Изменить")
        headline.performScrollTo().performTextClearance()
        headline.performTextInput("Обновлённый отзыв")
        publish.performClick()
        await("Обновлённый отзыв")
        click("Удалить")
        compose.onNodeWithText("Ваш отзыв").assertDoesNotExist()
    }

    private fun search() {
        click("Описание")
        compose.onNodeWithContentDescription("Описание фильма").performTextInput("космос")
        compose.onNodeWithText("Найти фильм").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick) { it() }
        await(TITLE)
    }

    private fun await(text: String) = compose.waitUntil(8000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun awaitDescription(label: String) {
        compose.waitUntil(8000) { compose.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val TITLE = "Сигнал с далёкой орбиты"
        const val METADATA = "Signal from a Distant Orbit · 2024 · 12+ · 1 ч 52 мин"
    }
}
