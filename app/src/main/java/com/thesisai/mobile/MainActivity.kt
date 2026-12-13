
package com.thesisai.mobile

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    private val backgroundColor = Color.rgb(247, 248, 252)
    private val primaryColor = Color.rgb(101, 88, 211)
    private val darkColor = Color.rgb(39, 42, 58)
    private val mutedColor = Color.rgb(126, 130, 150)

    private val preferences by lazy {
        getSharedPreferences("thesisai_projects", MODE_PRIVATE)
    }

    private var pendingProjectId = ""
    private var pendingChapter = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = backgroundColor
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        showDashboard()
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK) return

        val uri = data?.data ?: return

        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: SecurityException) {
            // Continue using the selected URI if persistence is unavailable.
        }

        when (requestCode) {
            in 1..3 -> {
                saveChapterFile(
                    uri,
                    pendingProjectId,
                    pendingChapter
                )
            }

            4 -> {
                saveDatasetFile(uri, pendingProjectId)
            }
        }
    }

    private fun showDashboard() {
        val scrollView = ScrollView(this)
        scrollView.setBackgroundColor(backgroundColor)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(22, 28, 22, 28)

        scrollView.addView(container)

        container.addView(text("ThesisAI", 28f, darkColor, true))
        container.addView(
            text("Your AI-powered research assistant", 14f, mutedColor)
        )

        addSpace(container, 28)

        container.addView(text("Welcome back!", 23f, darkColor, true))
        container.addView(
            text(
                "Turn your research into a complete, working system.",
                14f,
                mutedColor
            )
        )

        addSpace(container, 24)

        val projectCard = card()
        projectCard.addView(
            text("MY RESEARCH PROJECT", 12f, mutedColor, true)
        )
        projectCard.addView(
            text("Start a new thesis project", 19f, darkColor, true)
        )
        projectCard.addView(
            text(
                "Create and manage your research projects.",
                14f,
                mutedColor
            )
        )
        projectCard.addView(
            createButton("Create New Project") {
                showCreateProject()
            }
        )

        container.addView(projectCard)

        addSpace(container, 24)

        container.addView(
            text("SAVED PROJECTS", 13f, primaryColor, true)
        )
        container.addView(
            text("Your research projects", 21f, darkColor, true)
        )

        addSpace(container, 12)
        displaySavedProjects(container)

        addSpace(container, 24)

        container.addView(
            text("AI WORKSPACE", 13f, primaryColor, true)
        )
        container.addView(
            text("Research tools", 21f, darkColor, true)
        )

        addSpace(container, 12)

        addFeatureCard(
            container, "01",
            "Upload Thesis Chapters",
            "Submit Chapters 1–3 in DOCX or PDF format."
        )

        addFeatureCard(
            container, "02",
            "Upload Dataset",
            "Import Excel or CSV files for data analysis."
        )

        addFeatureCard(
            container, "03",
            "AI Research Analysis",
            "Analyze your research, methodology, and dataset."
        )

        addFeatureCard(
            container, "04",
            "Machine Learning",
            "Evaluate algorithms and optimize model performance."
        )

        addFeatureCard(
            container, "05",
            "Generate Website System",
            "Build a complete website based on your thesis."
        )

        addFeatureCard(
            container, "06",
            "Generate Final Outputs",
            "Prepare your revised Chapters 1–5 and website ZIP."
        )

        addSpace(container, 24)

        container.addView(
            text(
                "ThesisAI Mobile • Version 1.0",
                12f,
                mutedColor
            ).apply {
                gravity = Gravity.CENTER
            }
        )

        setContentView(scrollView)
    }

    private fun showCreateProject() {
        val scrollView = ScrollView(this)
        scrollView.setBackgroundColor(backgroundColor)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(22, 28, 22, 28)

        scrollView.addView(container)

        container.addView(
            text("Create New Project", 26f, darkColor, true)
        )
        container.addView(
            text(
                "Enter the details of your research project.",
                14f,
                mutedColor
            )
        )

        addSpace(container, 24)

        val projectTitle = createInput("Enter project title")
        val researchTitle = createInput("Enter complete research title")
        val description = createInput(
            "Describe your research project", true
        )
        val objectives = createInput(
            "Enter your research objectives", true
        )

        addField(container, "Project Title *", projectTitle)
        addField(container, "Research Title", researchTitle)
        addField(container, "Research Description", description)
        addField(container, "Research Objectives", objectives)

        addSpace(container, 16)

        container.addView(
            createButton("Save Project") {

                val title = projectTitle.text.toString().trim()

                if (title.isEmpty()) {
                    projectTitle.error = "Project title is required."
                    projectTitle.requestFocus()
                    return@createButton
                }

                val projects = getProjects()

                val project = JSONObject().apply {
                    put("id", System.currentTimeMillis().toString())
                    put("projectTitle", title)
                    put(
                        "researchTitle",
                        researchTitle.text.toString().trim()
                    )
                    put(
                        "description",
                        description.text.toString().trim()
                    )
                    put(
                        "objectives",
                        objectives.text.toString().trim()
                    )
                }

                projects.put(project)

                preferences.edit()
                    .putString("projects", projects.toString())
                    .apply()

                Toast.makeText(
                    this,
                    "Project saved successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                showDashboard()
            }
        )

        container.addView(
            createButton("Back to Dashboard") {
                showDashboard()
            }
        )

        setContentView(scrollView)
    }

    private fun displaySavedProjects(parent: LinearLayout) {
        val projects = getProjects()

        if (projects.length() == 0) {
            val emptyCard = card()

            emptyCard.addView(
                text("No projects yet.", 16f, darkColor, true)
            )
            emptyCard.addView(
                text(
                    "Your saved research projects will appear here.",
                    14f,
                    mutedColor
                )
            )

            parent.addView(emptyCard)
            return
        }

        for (index in projects.length() - 1 downTo 0) {
            val project = projects.optJSONObject(index) ?: continue
            val projectCard = card()

            projectCard.addView(
                text(
                    project.optString("projectTitle"),
                    18f,
                    darkColor,
                    true
                )
            )

            val researchTitle = project.optString("researchTitle")

            if (researchTitle.isNotEmpty()) {
                projectCard.addView(
                    text(researchTitle, 14f, mutedColor)
                )
            }

            projectCard.addView(
                createButton("View Project") {
                    showProjectDetails(project)
                }
            )

            parent.addView(projectCard)
            addSpace(parent, 10)
        }
    }

    private fun showProjectDetails(project: JSONObject) {
        val scrollView = ScrollView(this)
        scrollView.setBackgroundColor(backgroundColor)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(22, 28, 22, 28)

        scrollView.addView(container)

        container.addView(
            text("Project Details", 26f, darkColor, true)
        )

        addSpace(container, 20)

        addDetail(
            container,
            "Project Title",
            project.optString("projectTitle")
        )

        addDetail(
            container,
            "Research Title",
            project.optString("researchTitle")
        )

        addDetail(
            container,
            "Research Description",
            project.optString("description")
        )

        addDetail(
            container,
            "Research Objectives",
            project.optString("objectives")
        )

        addSpace(container, 16)

        container.addView(
            text("THESIS CHAPTERS", 14f, primaryColor, true)
        )

        container.addView(
            text(
                "Upload your research chapters in PDF or DOCX format.",
                14f,
                mutedColor
            )
        )

        addSpace(container, 12)

        addChapterUpload(
            container, project, 1, "Chapter 1"
        )

        addChapterUpload(
            container, project, 2, "Chapter 2"
        )

        addChapterUpload(
            container, project, 3, "Chapter 3"
        )

        addSpace(container, 20)

        container.addView(
            text("RESEARCH DATASET", 14f, primaryColor, true)
        )

        container.addView(
            text(
                "Upload your research dataset in CSV or Excel format.",
                14f,
                mutedColor
            )
        )

        addSpace(container, 12)

        addDatasetUpload(container, project)

        addSpace(container, 20)

        container.addView(
            createButton("Back to Dashboard") {
                showDashboard()
            }
        )

        setContentView(scrollView)
    }

    private fun addChapterUpload(
        parent: LinearLayout,
        project: JSONObject,
        chapter: Int,
        chapterTitle: String
    ) {
        val chapterCard = card()

        chapterCard.addView(
            text(chapterTitle, 17f, darkColor, true)
        )

        val fileName = project.optString("chapter${chapter}Name")

        chapterCard.addView(
            text(
                if (fileName.isBlank()) {
                    "No file uploaded yet."
                } else {
                    "Selected file: $fileName"
                },
                13f,
                mutedColor
            )
        )

        chapterCard.addView(
            createButton(
                if (fileName.isBlank()) {
                    "Upload $chapterTitle"
                } else {
                    "Replace $chapterTitle"
                }
            ) {
                openChapterPicker(project, chapter)
            }
        )

        parent.addView(chapterCard)
        addSpace(parent, 12)
    }

    private fun openChapterPicker(
        project: JSONObject,
        chapter: Int
    ) {
        pendingProjectId = project.optString("id")
        pendingChapter = chapter

        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"

            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "application/pdf",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                )
            )

            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }

        try {
            startActivityForResult(intent, chapter)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to open file picker.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun saveChapterFile(
        uri: Uri,
        projectId: String,
        chapter: Int
    ) {
        val projects = getProjects()
        var updated = false

        val fileName = getFileName(uri)

        for (index in 0 until projects.length()) {
            val project = projects.optJSONObject(index) ?: continue

            if (project.optString("id") == projectId) {
                project.put("chapter${chapter}Uri", uri.toString())
                project.put("chapter${chapter}Name", fileName)

                projects.put(index, project)
                updated = true
                break
            }
        }

        if (updated) {
            preferences.edit()
                .putString("projects", projects.toString())
                .apply()

            Toast.makeText(
                this,
                "Chapter $chapter uploaded successfully!",
                Toast.LENGTH_SHORT
            ).show()

            val savedProject = findProject(projectId)

            if (savedProject != null) {
                showProjectDetails(savedProject)
            } else {
                showDashboard()
            }
        } else {
            Toast.makeText(
                this,
                "Project could not be found.",
                Toast.LENGTH_LONG
            ).show()

            showDashboard()
        }
    }

    private fun addDatasetUpload(
        parent: LinearLayout,
        project: JSONObject
    ) {
        val datasetCard = card()

        datasetCard.addView(
            text("Research Dataset", 17f, darkColor, true)
        )

        val fileName = project.optString("datasetName")

        datasetCard.addView(
            text(
                if (fileName.isBlank()) {
                    "No dataset uploaded yet."
                } else {
                    "Selected file: $fileName"
                },
                13f,
                mutedColor
            )
        )

        datasetCard.addView(
            createButton(
                if (fileName.isBlank()) {
                    "Upload Dataset"
                } else {
                    "Replace Dataset"
                }
            ) {
                openDatasetPicker(project)
            }
        )

        parent.addView(datasetCard)
    }

    private fun openDatasetPicker(project: JSONObject) {
        pendingProjectId = project.optString("id")

        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"

            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "text/csv",
                    "application/vnd.ms-excel",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                )
            )

            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }

        try {
            startActivityForResult(intent, 4)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to open dataset file picker.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun saveDatasetFile(
        uri: Uri,
        projectId: String
    ) {
        val projects = getProjects()
        var updated = false

        val fileName = getFileName(uri)

        for (index in 0 until projects.length()) {
            val project = projects.optJSONObject(index) ?: continue

            if (project.optString("id") == projectId) {
                project.put("datasetUri", uri.toString())
                project.put("datasetName", fileName)

                projects.put(index, project)
                updated = true
                break
            }
        }

        if (updated) {
            preferences.edit()
                .putString("projects", projects.toString())
                .apply()

            Toast.makeText(
                this,
                "Dataset selected successfully!",
                Toast.LENGTH_SHORT
            ).show()

            val savedProject = findProject(projectId)

            if (savedProject != null) {
                showProjectDetails(savedProject)
            } else {
                showDashboard()
            }
        } else {
            Toast.makeText(
                this,
                "Project could not be found.",
                Toast.LENGTH_LONG
            ).show()

            showDashboard()
        }
    }

    private fun findProject(projectId: String): JSONObject? {
        val projects = getProjects()

        for (index in 0 until projects.length()) {
            val project = projects.optJSONObject(index) ?: continue

            if (project.optString("id") == projectId) {
                return project
            }
        }

        return null
    }

    private fun getFileName(uri: Uri): String {
        var result = "Selected file"

        contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val columnIndex =
                    cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)

                if (columnIndex >= 0) {
                    result = cursor.getString(columnIndex) ?: result
                }
            }
        }

        return result
    }

    private fun addDetail(
        parent: LinearLayout,
        label: String,
        value: String
    ) {
        parent.addView(
            text(label, 14f, primaryColor, true)
        )

        parent.addView(
            text(
                if (value.isBlank()) "Not provided" else value,
                16f,
                darkColor
            )
        )

        addSpace(parent, 14)
    }

    private fun getProjects(): JSONArray {
        val saved = preferences.getString("projects", "[]")

        return try {
            JSONArray(saved)
        } catch (e: Exception) {
            JSONArray()
        }
    }

    private fun addField(
        parent: LinearLayout,
        label: String,
        input: EditText
    ) {
        parent.addView(text(label, 14f, darkColor, true))
        addSpace(parent, 5)
        parent.addView(input)
        addSpace(parent, 16)
    }

    private fun createInput(
        hintText: String,
        multiline: Boolean = false
    ): EditText {
        return EditText(this).apply {
            hint = hintText
            textSize = 15f
            setTextColor(darkColor)
            setHintTextColor(mutedColor)
            setPadding(14, 12, 14, 12)
            setBackgroundColor(Color.WHITE)

            if (multiline) {
                minLines = 3
                gravity = Gravity.TOP
                inputType =
                    android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            } else {
                inputType =
                    android.text.InputType.TYPE_CLASS_TEXT
            }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun addFeatureCard(
        parent: LinearLayout,
        number: String,
        title: String,
        description: String
    ) {
        val feature = card()

        feature.addView(text(number, 13f, primaryColor, true))
        feature.addView(text(title, 17f, darkColor, true))
        feature.addView(text(description, 14f, mutedColor))

        feature.addView(
            createButton("Open") {
                showMessage(
                    "$title will be implemented in a later step."
                )
            }
        )

        parent.addView(feature)
        addSpace(parent, 12)
    }

    private fun card(): LinearLayout {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(18, 18, 18, 18)
        layout.setBackgroundColor(Color.WHITE)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.bottomMargin = 4
        layout.layoutParams = params

        return layout
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)

            if (bold) {
                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )
            }

            setPadding(0, 5, 0, 5)
        }
    }

    private fun createButton(
        label: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setBackgroundColor(primaryColor)
            setOnClickListener { action() }

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            params.topMargin = 12
            layoutParams = params
        }
    }

    private fun addSpace(
        parent: LinearLayout,
        height: Int
    ) {
        val space = View(this)

        parent.addView(
            space,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                height
            )
        )
    }

    private fun showMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
    