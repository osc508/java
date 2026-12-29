package io.github.osc508.kotlin

import io.github.osc508.ActionName
import io.github.osc508.ActionRequest
import io.github.osc508.Client
import io.github.osc508.Element
import io.github.osc508.Role
import io.github.osc508.Selection
import io.github.osc508.Tree
import io.github.osc508.TreeError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Uses the library as a Kotlin program would. That this compiles is most of the test. */
class KotlinTest {
    @Test
    fun `describes a program and takes actions`() {
        val written = StringBuilder()
        val actions = mutableListOf<String>()
        Client("test") { written.append(it) }
            .onDemand { actions += "demand" }
            .onAction { action: ActionRequest -> actions += "${action.name()} ${action.key()}" }
            .use { client ->
                client.start()
                client.feed("\u001b[?2508;2\$y\u001b[?62c\u001b[?508;2y")
                assertTrue(client.wanted())

                val fruit = listOf("Apples", "Bananas")
                val list = Element(Role.LISTBOX, "fruit")
                    .label("Fruit")
                    .children(fruit.mapIndexed { i, name ->
                        Element(Role.OPTION, name).label(name).selected(i == 0)
                            .pos(i + 1).size(fruit.size).actions(ActionName.CLICK)
                    })
                val error: TreeError? = client.publish(Tree(list).focus("Apples"))
                assertNull(error)

                assertTrue(client.feed("\u001b[?508;4;0;3;1y"))
                client.feed("\u001b[?508;3y")
                client.suspend()
            }
        assertEquals(listOf("demand", "CLICK Bananas"), actions)
        assertTrue("\u001b]508;t=update:f=1;" in written)
    }

    @Test
    fun `knows what can be null`() {
        val slider = Element(Role.SLIDER, null).num(42).min(0.5).checked(true).label(null)
        // These only compile if Kotlin sees the annotations.
        val num: Double? = slider.num()
        val role: Role = slider.role()
        assertEquals("slider checked=true num=42", Tree(slider).format())
        assertEquals(42.0, num)
        assertEquals(Role.SLIDER, role)
        val value: String = ActionRequest.setValue("key", "a👋b").value() ?: ""
        assertEquals(3, Selection(2, 2).focusIndex(value))
    }
}
