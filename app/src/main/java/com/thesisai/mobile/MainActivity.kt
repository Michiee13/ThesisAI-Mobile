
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
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import java.io.BufferedOutputStream
import java.io.InputStream
import java.io.IOException
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private val backgroundColor = Color.rgb(247, 248, 252)
    private val primaryColor = Color.rgb(101, 88, 211)
    private val darkColor = Color.rgb(39, 42, 58)
    private val mutedColor = Color.rgb(126, 130, 150)

    private val backendBaseUrl =
        "https://thesisai-backend.onrender.com"

    private val healthUrl = "$backendBaseUrl/health"
    private val uploadUrl = "$backendBaseUrl/upload"
    private val analysisUrl = "$backendBaseUrl/analyze-file"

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
            // Continue using the selected URI.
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
            container,
            "01",
            "Upload Thesis Chapters",
            "Submit Chapters 1–3 in DOCX or PDF format."
        )

        addFeatureCard(
            container,
            "02",
            "Upload Dataset",
            "Import Excel or CSV files for data analysis."
        )

        addFeatureCard(
            container,
            "03",
            "AI Research Analysis",
            "Analyze your research, methodology, and dataset."
        )

        addFeatureCard(
            container,
            "04",
            "Machine Learning",
            "Evaluate algorithms and optimize model performance."
        )

        addFeatureCard(
            container,
            "05",
            "Generate Website System",
            "Build a complete website based on your thesis."
        )

        addFeatureCard(
            container,
            "06",
            "Generate Final Outputs",
            "Prepare your revised Chapters 1–5 and website ZIP."
        )

        addSpace(container, 24)

        val backendCard = card()

        backendCard.addView(
            text("BACKEND CONNECTION", 13f, primaryColor, true)
        )

        backendCard.addView(
            text("ThesisAI Server", 19f, darkColor, true)
        )

        val backendStatus = text(
            "Status: Not checked yet",
            14f,
            mutedColor
        )

        backendCard.addView(backendStatus)

        backendCard.addView(
            createButton("Check Backend Connection") {
                backendStatus.text = "Status: Connecting..."
                backendStatus.setTextColor(primaryColor)

                checkBackendConnection(backendStatus)
            }
        )

        container.addView(backendCard)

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

    private fun checkBackendConnection(statusView: TextView) {
        thread {
            var resultMessage: String
            var connected = false

            try {
                val connection =
                    URL(healthUrl).openConnection() as HttpURLConnection

                connection.requestMethod = "GET"
                connection.connectTimeout = 60000
                connection.readTimeout = 180000

                try {
                    val responseCode = connection.responseCode

                    val response = if (responseCode in 200..299) {
                        connection.inputStream.bufferedReader().use {
                            it.readText()
                        }
                    } else {
                        connection.errorStream?.bufferedReader()?.use {
                            it.readText()
                        } ?: "No error details available."
                    }

                    connected = responseCode in 200..299

                    resultMessage = if (connected) {
                        "Status: Connected\nHTTP: $responseCode\n$response"
                    } else {
                        "Status: Failed\nHTTP: $responseCode\n$response"
                    }

                } finally {
                    connection.disconnect()
                }

            } catch (e: Exception) {
                resultMessage =
                    "Status: Connection failed\n${e.localizedMessage ?: "Unknown error"}"
            }

            runOnUiThread {
                statusView.text = resultMessage

                statusView.setTextColor(
                    if (connected) {
                        Color.rgb(35, 150, 90)
                    } else {
                        Color.RED
                    }
                )
            }
        }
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
            "Describe your research project",
            true
        )

        val objectives = createInput(
            "Enter your research objectives",
            true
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

        addChapterUpload(container, project, 1, "Chapter 1")
        addChapterUpload(container, project, 2, "Chapter 2")
        addChapterUpload(container, project, 3, "Chapter 3")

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
        val uploaded = project.optBoolean(
            "chapter${chapter}Uploaded",
            false
        )

        val statusText = when {
            fileName.isBlank() -> "No file uploaded yet."
            uploaded -> "Uploaded to server: $fileName"
            else -> "Saved on this device only: $fileName"
        }

        chapterCard.addView(
            text(
                statusText,
                13f,
                if (uploaded) Color.rgb(35, 150, 90) else mutedColor
            )
        )

        chapterCard.addView(
            createButton(
                if (uploaded) {
                    "Replace $chapterTitle"
                } else {
                    "Upload $chapterTitle"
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
        val fileType = "chapter$chapter"
        val fileName = getFileName(uri)

        if (findProject(projectId) == null) {
            showMessage("Project could not be found.")
            showDashboard()
            return
        }

        Toast.makeText(
            this,
            "Uploading Chapter $chapter. Please wait...",
            Toast.LENGTH_LONG
        ).show()

        uploadFileToBackend(
            uri,
            projectId,
            fileType,
            fileName
        ) { success, response, error ->

            if (success && response != null) {

                val saved = saveUploadedFileDetails(
                    projectId,
                    fileType,
                    uri,
                    fileName,
                    response
                )

                if (saved) {
                    Toast.makeText(
                        this,
                        "Chapter $chapter uploaded successfully!",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        "Upload succeeded, but local project details could not be saved.",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } else {
                Toast.makeText(
                    this,
                    "Chapter upload failed: $error",
                    Toast.LENGTH_LONG
                ).show()
            }

            val savedProject = findProject(projectId)

            if (savedProject != null) {
                showProjectDetails(savedProject)
            } else {
                showDashboard()
            }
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
        val uploaded = project.optBoolean("datasetUploaded", false)
        val storedName = project.optString("datasetStoredName")

        val statusText = when {
            fileName.isBlank() -> "No dataset uploaded yet."
            uploaded -> "Uploaded to server: $fileName"
            else -> "Saved on this device only: $fileName"
        }

        datasetCard.addView(
            text(
                statusText,
                13f,
                if (uploaded) Color.rgb(35, 150, 90) else mutedColor
            )
        )

        datasetCard.addView(
            createButton(
                if (uploaded) {
                    "Replace Dataset"
                } else {
                    "Upload Dataset"
                }
            ) {
                openDatasetPicker(project)
            }
        )

        if (uploaded && storedName.isNotBlank()) {
            datasetCard.addView(
                createButton("Analyze Dataset") {
                    analyzeUploadedDataset(project)
                }
            )
        }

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
        val fileName = getFileName(uri)

        if (findProject(projectId) == null) {
            showMessage("Project could not be found.")
            showDashboard()
            return
        }

        Toast.makeText(
            this,
            "Uploading dataset. Please wait...",
            Toast.LENGTH_LONG
        ).show()

        uploadFileToBackend(
            uri,
            projectId,
            "dataset",
            fileName
        ) { success, response, error ->

            if (success && response != null) {

                val saved = saveUploadedFileDetails(
                    projectId,
                    "dataset",
                    uri,
                    fileName,
                    response
                )

                if (saved) {
                    Toast.makeText(
                        this,
                        "Dataset uploaded successfully!",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        "Upload succeeded, but local project details could not be saved.",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } else {
                Toast.makeText(
                    this,
                    "Dataset upload failed: $error",
                    Toast.LENGTH_LONG
                ).show()
            }

            val savedProject = findProject(projectId)

            if (savedProject != null) {
                showProjectDetails(savedProject)
            } else {
                showDashboard()
            }
        }
    }

    // Calls the deployed /analyze-file endpoint using the stored filename.
    private fun analyzeUploadedDataset(project: JSONObject) {
        val projectId = project.optString("id")
        val storedName = project.optString("datasetStoredName")

        if (projectId.isBlank() || storedName.isBlank()) {
            showMessage("Dataset upload information is incomplete. Please upload it again.")
            return
        }

        Toast.makeText(
            this,
            "Analyzing dataset. Please wait...",
            Toast.LENGTH_LONG
        ).show()

        thread {
            var responseObject: JSONObject? = null
            var errorMessage = ""
            var success = false
            var connection: HttpURLConnection? = null

            try {
                connection =
                    URL(analysisUrl).openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.connectTimeout = 60000
                connection.readTimeout = 180000

                connection.setRequestProperty(
                    "Accept",
                    "application/json"
                )

                connection.setRequestProperty(
                    "Content-Type",
                    "application/x-www-form-urlencoded; charset=UTF-8"
                )

                fun encode(value: String): String {
                    return URLEncoder.encode(value, "UTF-8")
                }

                val requestBody = listOf(
                    "project_id=${encode(projectId)}",
                    "file_type=${encode("dataset")}",
                    "stored_filename=${encode(storedName)}"
                ).joinToString("&")

                connection.outputStream.use { output ->
                    output.write(requestBody.toByteArray(Charsets.UTF_8))
                    output.flush()
                }

                val responseCode = connection.responseCode

                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader().use {
                        it.readText()
                    }
                } else {
                    connection.errorStream?.bufferedReader()?.use {
                        it.readText()
                    } ?: "No server error details available."
                }

                if (responseCode in 200..299) {
                    responseObject = JSONObject(responseText)

                    success =
                        responseObject.optString("status") == "analyzed"

                    if (!success) {
                        errorMessage = responseObject.optString(
                            "message",
                            "The server did not return an analysis result."
                        )
                    }
                } else {
                    errorMessage = "HTTP $responseCode: $responseText"
                }

            } catch (e: Exception) {
                errorMessage =
                    e.localizedMessage ?: "Unknown analysis error."
            } finally {
                connection?.disconnect()
            }

            runOnUiThread {
                if (success && responseObject != null) {
                    showDatasetAnalysis(project, responseObject!!)
                } else {
                    Toast.makeText(
                        this,
                        "Dataset analysis failed: $errorMessage",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Displays the generic dataset profile returned by the backend.
    private fun showDatasetAnalysis(
        project: JSONObject,
        response: JSONObject
    ) {
        val result = response.optJSONObject("result")

        if (result == null) {
            showMessage("The server response did not contain analysis results.")
            return
        }

        val scrollView = ScrollView(this)
        scrollView.setBackgroundColor(backgroundColor)

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(22, 28, 22, 28)

        scrollView.addView(container)

        container.addView(
            text("Dataset Analysis", 26f, darkColor, true)
        )

        container.addView(
            text(
                project.optString("projectTitle"),
                15f,
                mutedColor
            )
        )

        addSpace(container, 18)

        val overviewCard = card()

        overviewCard.addView(
            text("DATASET OVERVIEW", 14f, primaryColor, true)
        )

        addAnalysisMetric(
            overviewCard,
            "Total records",
            result.optString("row_count", "0")
        )

        addAnalysisMetric(
            overviewCard,
            "Total columns",
            result.optString("column_count", "0")
        )

        addAnalysisMetric(
            overviewCard,
            "Usable columns",
            result.optString("usable_column_count", "0")
        )

        addAnalysisMetric(
            overviewCard,
            "Rows with missing values",
            result.optString("rows_with_missing_values", "0")
        )

        addAnalysisMetric(
            overviewCard,
            "Exact duplicate rows",
            result.optString("duplicate_rows", "0")
        )

        container.addView(overviewCard)
        addSpace(container, 12)

        addAnalysisArraySection(
            container,
            "Completely Empty Columns",
            result.optJSONArray("empty_columns")
        )

        addAnalysisArraySection(
            container,
            "Mostly Empty Columns",
            result.optJSONArray("mostly_empty_columns")
        )

        addAnalysisArraySection(
            container,
            "Constant Columns",
            result.optJSONArray("constant_columns")
        )

        addAnalysisArraySection(
            container,
            "Identifier Columns",
            result.optJSONArray("identifier_columns")
        )

        addAnalysisObjectSection(
            container,
            "Missing Values by Column",
            result.optJSONObject("missing_values")
        )

        addAnalysisObjectSection(
            container,
            "Numeric Outlier Screening",
            result.optJSONObject("numeric_outliers")
        )

        addAnalysisAnomaliesSection(
            container,
            result.optJSONObject("numeric_value_anomalies")
        )

        addAnalysisObjectSection(
            container,
            "Numeric Summary",
            result.optJSONObject("numeric_summary")
        )

        addAnalysisObjectSection(
            container,
            "Categorical Summary",
            result.optJSONObject("categorical_summary")
        )

        addAnalysisArraySection(
            container,
            "Warnings and Review Notes",
            result.optJSONArray("warnings")
        )

        addSpace(container, 20)

        container.addView(
            createButton("Back to Project Details") {
                showProjectDetails(project)
            }
        )

        container.addView(
            createButton("Back to Dashboard") {
                showDashboard()
            }
        )

        setContentView(scrollView)
    }

    private fun addAnalysisMetric(
        parent: LinearLayout,
        label: String,
        value: String
    ) {
        parent.addView(
            text(label, 13f, mutedColor)
        )

        parent.addView(
            text(value, 19f, darkColor, true)
        )

        addSpace(parent, 8)
    }

    private fun addAnalysisArraySection(
        parent: LinearLayout,
        title: String,
        values: JSONArray?
    ) {
        if (values == null || values.length() == 0) return

        val section = card()

        section.addView(
            text(title, 16f, darkColor, true)
        )

        for (index in 0 until values.length()) {
            section.addView(
                text(
                    "• ${values.optString(index)}",
                    14f,
                    mutedColor
                )
            )
        }

        parent.addView(section)
        addSpace(parent, 12)
    }

    private fun addAnalysisObjectSection(
        parent: LinearLayout,
        title: String,
        values: JSONObject?
    ) {
        if (values == null || values.length() == 0) return

        val section = card()

        section.addView(
            text(title, 16f, darkColor, true)
        )

        val keys = values.keys()

        while (keys.hasNext()) {
            val key = keys.next()
            val value = values.opt(key)

            section.addView(
                text(key, 14f, primaryColor, true)
            )

            section.addView(
                text(
                    formatJsonValue(value),
                    13f,
                    mutedColor
                )
            )

            addSpace(section, 6)
        }

        parent.addView(section)
        addSpace(parent, 12)
    }

    private fun addAnalysisAnomaliesSection(
        parent: LinearLayout,
        anomalies: JSONObject?
    ) {
        if (anomalies == null || anomalies.length() == 0) return

        val section = card()

        section.addView(
            text(
                "Potential Unusual Numeric Values",
                16f,
                darkColor,
                true
            )
        )

        section.addView(
            text(
                "These are screening results only. Verify them using your questionnaire, codebook, or research methodology.",
                13f,
                mutedColor
            )
        )

        val keys = anomalies.keys()

        while (keys.hasNext()) {
            val columnName = keys.next()
            val details = anomalies.optJSONObject(columnName) ?: continue

            section.addView(
                text(columnName, 15f, primaryColor, true)
            )

            section.addView(
                text(
                    "Detection method: ${details.optString("method", "Not specified")}",
                    13f,
                    darkColor
                )
            )

            section.addView(
                text(
                    "Potential values: ${formatJsonValue(details.opt("anomaly_values"))}",
                    13f,
                    darkColor
                )
            )

            section.addView(
                text(
                    "Number of flagged records: ${details.optString("anomaly_count", "0")}",
                    13f,
                    darkColor
                )
            )

            section.addView(
                text(
                    "Spreadsheet rows: ${formatJsonValue(details.opt("spreadsheet_row_numbers"))}",
                    13f,
                    darkColor
                )
            )

            section.addView(
                text(
                    details.optString("description"),
                    13f,
                    mutedColor
                )
            )

            addSpace(section, 12)
        }

        parent.addView(section)
        addSpace(parent, 12)
    }

    private fun formatJsonValue(value: Any?): String {
        return when (value) {
            null, JSONObject.NULL -> "None"
            is JSONObject -> value.toString(2)
            is JSONArray -> value.toString()
            else -> value.toString()
        }
    }

    private fun uploadFileToBackend(
        uri: Uri,
        projectId: String,
        fileType: String,
        fileName: String,
        onResult: (Boolean, JSONObject?, String) -> Unit
    ) {
        thread {
            var responseObject: JSONObject? = null
            var errorMessage = ""
            var success = false

            var connection: HttpURLConnection? = null

            try {
                val boundary = "----ThesisAI${UUID.randomUUID()}"

                connection =
                    URL(uploadUrl).openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.connectTimeout = 60000
                connection.readTimeout = 180000

                connection.setRequestProperty(
                    "Accept",
                    "application/json"
                )

                connection.setRequestProperty(
                    "Content-Type",
                    "multipart/form-data; boundary=$boundary"
                )

                connection.setChunkedStreamingMode(1024 * 1024)

                val output = BufferedOutputStream(
                    connection.outputStream
                )

                fun writeText(value: String) {
                    output.write(value.toByteArray(Charsets.UTF_8))
                }

                writeText("--$boundary\r\n")
                writeText(
                    "Content-Disposition: form-data; name=\"project_id\"\r\n\r\n"
                )
                writeText("$projectId\r\n")

                writeText("--$boundary\r\n")
                writeText(
                    "Content-Disposition: form-data; name=\"file_type\"\r\n\r\n"
                )
                writeText("$fileType\r\n")

                val safeFileName = fileName
                    .replace("\\", "_")
                    .replace("\"", "_")
                    .replace("\r", "_")
                    .replace("\n", "_")

                val mimeType = contentResolver.getType(uri)
                    ?: getMimeTypeFromExtension(fileName)

                writeText("--$boundary\r\n")

                writeText(
                    "Content-Disposition: form-data; " +
                        "name=\"file\"; filename=\"$safeFileName\"\r\n"
                )

                writeText(
                    "Content-Type: $mimeType\r\n\r\n"
                )

                val inputStream: InputStream =
                    contentResolver.openInputStream(uri)
                        ?: throw IOException(
                            "Unable to read the selected file."
                        )

                inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)

                    while (true) {
                        val bytesRead = input.read(buffer)

                        if (bytesRead == -1) break

                        output.write(buffer, 0, bytesRead)
                    }
                }

                writeText("\r\n")
                writeText("--$boundary--\r\n")

                output.flush()
                output.close()

                val responseCode = connection.responseCode

                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader().use {
                        it.readText()
                    }
                } else {
                    connection.errorStream?.bufferedReader()?.use {
                        it.readText()
                    } ?: "No server error details available."
                }

                if (responseCode in 200..299) {
                    responseObject = JSONObject(responseText)

                    success =
                        responseObject.optString("status") == "uploaded"

                    if (!success) {
                        errorMessage =
                            responseObject.optString(
                                "message",
                                "Unexpected server response."
                            )
                    }

                } else {
                    errorMessage =
                        "HTTP $responseCode: $responseText"
                }

            } catch (e: Exception) {
                errorMessage =
                    e.localizedMessage ?: "Unknown upload error."
            } finally {
                connection?.disconnect()
            }

            runOnUiThread {
                onResult(success, responseObject, errorMessage)
            }
        }
    }

    private fun getMimeTypeFromExtension(fileName: String): String {
        return when (fileName.substringAfterLast(".", "").lowercase()) {
            "pdf" -> "application/pdf"

            "docx" ->
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

            "csv" -> "text/csv"

            "xls" -> "application/vnd.ms-excel"

            "xlsx" ->
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

            else -> "application/octet-stream"
        }
    }

    private fun saveUploadedFileDetails(
        projectId: String,
        fileType: String,
        uri: Uri,
        fileName: String,
        response: JSONObject
    ): Boolean {
        val projects = getProjects()

        for (index in 0 until projects.length()) {
            val project = projects.optJSONObject(index) ?: continue

            if (project.optString("id") == projectId) {

                project.put("${fileType}Uri", uri.toString())
                project.put("${fileType}Name", fileName)

                project.put("${fileType}Uploaded", true)

                project.put(
                    "${fileType}StoredName",
                    response.optString("stored_filename")
                )

                project.put(
                    "${fileType}SizeBytes",
                    response.optLong("size_bytes")
                )

                projects.put(index, project)

                preferences.edit()
                    .putString("projects", projects.toString())
                    .apply()

                return true
            }
        }

        return false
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
