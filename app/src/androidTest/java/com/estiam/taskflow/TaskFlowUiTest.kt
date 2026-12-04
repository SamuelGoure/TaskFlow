package com.estiam.taskflow

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.Matchers.allOf
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end UI tests with Espresso.
 * They use the real app database; each test uses a unique title so it never collides with existing data.
 */
@RunWith(AndroidJUnit4::class)
class TaskFlowUiTest {

    @Test
    fun createTask_appearsInTaskList() {
        val title = "Espresso task ${System.currentTimeMillis()}"
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.fab_add_task)).perform(click())

            onView(withId(R.id.input_title)).perform(replaceText(title), closeSoftKeyboard())
            onView(withId(R.id.input_description)).perform(replaceText("Created by an automated UI test"), closeSoftKeyboard())
            onView(withId(R.id.button_priority_high)).perform(click())
            onView(withId(R.id.button_save)).perform(click())

            // Back on the list: search for the new task so it is visible whatever the sort order.
            onView(withId(R.id.input_search)).perform(replaceText(title), closeSoftKeyboard())
            onView(withId(R.id.recycler_tasks)).check(matches(hasDescendant(withText(title))))
            // withText(title) alone is ambiguous: the search field contains the same text.
            // We target the title TextView of the list row instead.
            onView(allOf(withId(R.id.text_title), withText(title))).check(matches(isDisplayed()))
        }
    }

    @Test
    fun saveWithEmptyTitle_showsValidationError() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.fab_add_task)).perform(click())
            onView(withId(R.id.input_title)).perform(replaceText(""), closeSoftKeyboard())
            onView(withId(R.id.button_save)).perform(click())

            onView(withText("Title is required")).check(matches(isDisplayed()))
            // We stay on the form screen.
            onView(withId(R.id.button_save)).check(matches(isDisplayed()))
        }
    }
}
