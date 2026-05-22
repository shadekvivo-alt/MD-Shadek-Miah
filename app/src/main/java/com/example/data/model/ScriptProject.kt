package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "script_projects")
data class ScriptProject(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val rawScript: String,
    val scenesJson: String, // Packed JSON representing the parsed scenes list
    val language: String,   // "bangla" or "english"
    val voiceId: String,    // Avatar model voice selected
    val createdAt: Long = System.currentTimeMillis()
)
