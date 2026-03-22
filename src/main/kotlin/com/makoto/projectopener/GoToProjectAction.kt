package com.makoto.projectopener

import com.intellij.ide.impl.ProjectUtil
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.invokeLater
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.ui.popup.JBPopup
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dimension
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.nio.file.Paths
import javax.swing.DefaultListCellRenderer
import javax.swing.DefaultListModel
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.JScrollPane
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBTextField

class GoToProjectAction : DumbAwareAction() {

    override fun actionPerformed(e: AnActionEvent) {
        val discoveryService = ProjectDiscoveryService.getInstance()
        val settings = ProjectOpenerSettings.getInstance()
        val dataContext = e.dataContext

        ApplicationManager.getApplication().executeOnPooledThread {
            val projects = discoveryService.findProjects("")
            invokeLater {
                showProjectPopup(projects, settings.forceOpenInNewWindow, dataContext, e.project)
            }
        }
    }

    private fun showProjectPopup(
        allProjects: List<ProjectInfo>,
        forceNewWindow: Boolean,
        dataContext: com.intellij.openapi.actionSystem.DataContext,
        project: com.intellij.openapi.project.Project?
    ) {
        if (allProjects.isEmpty()) {
            com.intellij.openapi.ui.Messages.showMessageDialog(
                project,
                "No projects found. Add project root paths in Settings | Tools | Project Opener Makoto.",
                "No Projects",
                com.intellij.openapi.ui.Messages.getInformationIcon()
            )
            return
        }

        val listModel = DefaultListModel<ProjectInfo>()
        val list = JBList(listModel).apply {
            cellRenderer = object : DefaultListCellRenderer() {
                override fun getListCellRendererComponent(
                    list: JList<*>, value: Any?, index: Int,
                    isSelected: Boolean, cellHasFocus: Boolean
                ): Component {
                    val c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus)
                    text = (value as? ProjectInfo)?.displayText() ?: ""
                    border = JBUI.Borders.empty(2, 8)
                    return c
                }
            }
        }

        val textField = JBTextField().apply {
            emptyText.text = "Type to search projects..."
        }

        val scrollPane = JScrollPane(list)
        val panel = JPanel(BorderLayout()).apply {
            add(textField, BorderLayout.NORTH)
            add(scrollPane, BorderLayout.CENTER)
            preferredSize = Dimension(400, 300)
        }

        var popup: JBPopup? = null

        fun openSelected() {
            val selected = list.selectedValue as? ProjectInfo ?: return
            popup?.cancel()
            openProject(selected.path, forceNewWindow)
        }

        fun updateList() {
            val query = textField.text.trim().lowercase()
            listModel.clear()
            if (query.isNotEmpty()) {
                allProjects
                    .filter { it.name.lowercase().contains(query) || it.path.lowercase().contains(query) }
                    .forEach { listModel.addElement(it) }
                if (!listModel.isEmpty) {
                    list.selectedIndex = 0
                }
            }
        }

        textField.document.addDocumentListener(object : javax.swing.event.DocumentListener {
            override fun insertUpdate(e: javax.swing.event.DocumentEvent) = updateList()
            override fun removeUpdate(e: javax.swing.event.DocumentEvent) = updateList()
            override fun changedUpdate(e: javax.swing.event.DocumentEvent) = updateList()
        })

        textField.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                when (e.keyCode) {
                    KeyEvent.VK_DOWN -> {
                        val nextIndex = (list.selectedIndex + 1).coerceAtMost(listModel.size() - 1)
                        if (nextIndex >= 0) list.selectedIndex = nextIndex
                        e.consume()
                    }
                    KeyEvent.VK_UP -> {
                        val prevIndex = (list.selectedIndex - 1).coerceAtLeast(0)
                        list.selectedIndex = prevIndex
                        e.consume()
                    }
                    KeyEvent.VK_ENTER -> {
                        openSelected()
                        e.consume()
                    }
                    KeyEvent.VK_ESCAPE -> {
                        popup?.cancel()
                        e.consume()
                    }
                }
            }
        })

        list.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2) openSelected()
            }
        })

        popup = JBPopupFactory.getInstance()
            .createComponentPopupBuilder(panel, textField)
            .setTitle("Enter Project Name")
            .setRequestFocus(true)
            .setFocusable(true)
            .setMovable(true)
            .setResizable(true)
            .createPopup()

        if (project != null) {
            popup.showCenteredInCurrentWindow(project)
        } else {
            popup.showInBestPositionFor(dataContext)
        }
    }

    private fun openProject(path: String, forceNewWindow: Boolean) {
        val file = Paths.get(path).normalize()
        ProjectUtil.openOrImport(file, null, forceNewWindow)
    }
}
