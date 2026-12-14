package com.openardf.serialslinger.app

import com.openardf.serialslinger.model.CloneField
import com.openardf.serialslinger.model.EventProfileSupport
import com.openardf.serialslinger.model.EventType
import com.openardf.serialslinger.model.SavedCloneEditor
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dimension
import java.awt.GridLayout
import javax.swing.JComboBox
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextArea
import javax.swing.JTextField

/** These controls have no connection to the live form's immediate-write listeners. */
internal class DesktopCloneEditor(private val editor: SavedCloneEditor) {
    private val fields = JPanel(GridLayout(0, 2, 8, 4))
    private val event = JComboBox(editor.events.toTypedArray())
    private val inputs = editor.initial.mapValues { (field, text) ->
        val input: Component = if (field == CloneField.EVENT) {
            event.apply { selectedItem = EventType.valueOf(text) }
        } else {
            JTextField(text, 19)
        }
        fields.add(JLabel(editor.label(field)).apply { labelFor = input })
        fields.add(input)
        input
    }

    init {
        // Foxoring has a role-specific speed. Keep the draft speed if the user switches back.
        fun refreshSpeed() {
            inputs[CloneField.PATTERN_SPEED]?.isEnabled =
                EventProfileSupport.patternSpeedBelongsToTimedEventSettings(event.selectedItem as EventType)
        }
        event.addActionListener { refreshSpeed() }
        refreshSpeed()
    }

    fun show(parent: Component, save: (String) -> Unit): Boolean {
        val help = JTextArea(editor.help, 0, 40).apply {
            font = JLabel().font
            isEditable = false
            isOpaque = false
            lineWrap = true
            wrapStyleWord = true
        }
        val panel = JPanel(BorderLayout(0, 10)).apply {
            add(help, BorderLayout.NORTH)
            add(fields, BorderLayout.CENTER)
        }
        val scroll = JScrollPane(panel).apply {
            border = null
            preferredSize = Dimension(panel.preferredSize.width + 24, minOf(panel.preferredSize.height + 8, 480))
            verticalScrollBar.unitIncrement = 20
        }
        // Reuse the same controls after invalid input or a declined time warning.
        while (true) {
            val choice = JOptionPane.showOptionDialog(
                parent, scroll, SavedCloneEditor.title, JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, arrayOf(SavedCloneEditor.save, "Cancel"), "Cancel",
            )
            if (choice != 0) return false
            val result = runCatching {
                editor.prepare(inputs.mapValues { (_, input) ->
                    if (input === event) event.selectedItem.toString() else (input as JTextField).text
                })
            }
            val draft = result.getOrNull()
            if (draft == null) {
                JOptionPane.showMessageDialog(parent, result.exceptionOrNull()?.message, SavedCloneEditor.title, JOptionPane.ERROR_MESSAGE)
                continue
            }
            if (draft.warning != null && JOptionPane.showOptionDialog(
                    parent, draft.warning, SavedCloneEditor.title, JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                    null, arrayOf(SavedCloneEditor.save, "Cancel"), "Cancel",
                ) != 0
            ) continue
            try {
                save(draft.encoded)
                return true
            } catch (failure: Exception) {
                JOptionPane.showMessageDialog(parent, failure.message, SavedCloneEditor.title, JOptionPane.ERROR_MESSAGE)
            }
        }
    }
}
