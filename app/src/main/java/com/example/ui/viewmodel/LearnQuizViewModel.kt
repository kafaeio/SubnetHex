package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MissedQuizRecord
import com.example.data.ProPreferencesRepository
import com.example.domain.QuizQuestion
import com.example.domain.QuizTopic
import com.example.domain.SubnetQuizEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LearnSubTab(val label: String, val isProFeature: Boolean = false) {
    CHEAT_SHEET("Cheat Sheet"),
    QUIZ("Practice Quiz"),
    MOCK_EXAM("Mock Exam", isProFeature = true)
}

enum class ExamPhase {
    SETUP,
    RUNNING,
    FINISHED
}

data class ExamAnswerItem(
    val question: QuizQuestion,
    val selectedOption: String?
) {
    val isCorrect: Boolean
        get() = selectedOption == question.correctAnswer
}

data class MockExamState(
    val phase: ExamPhase = ExamPhase.SETUP,
    val questionCount: Int = 10,
    val timeLimitSeconds: Int = 300,
    val remainingSeconds: Int = 300,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val answers: Map<Int, String> = emptyMap(),
    val results: List<ExamAnswerItem> = emptyList(),
    val timedOut: Boolean = false
)

data class LearnQuizUiState(
    val activeSubTab: LearnSubTab = LearnSubTab.CHEAT_SHEET,
    val selectedTopic: QuizTopic = QuizTopic.ALL,
    val questionNumber: Int = 1,
    val currentQuestion: QuizQuestion = SubnetQuizEngine.generateQuestion(1, QuizTopic.ALL),
    val selectedOption: String? = null,
    val isChecked: Boolean = false,
    val isCorrect: Boolean? = null,
    val score: Int = 0,
    val attempted: Int = 0,
    val streak: Int = 0,
    val mockExam: MockExamState = MockExamState(),
    val missedHistory: List<MissedQuizRecord> = emptyList()
)

class LearnQuizViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = ProPreferencesRepository.getInstance(application)
    private val _state = MutableStateFlow(LearnQuizUiState())
    private var timerJob: Job? = null

    val uiState: StateFlow<LearnQuizUiState> = combine(
        _state,
        prefsRepo.missedQuizRecords
    ) { state, missed ->
        state.copy(missedHistory = missed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LearnQuizUiState())

    fun onSubTabSelected(tab: LearnSubTab) {
        _state.update { it.copy(activeSubTab = tab) }
    }

    fun onTopicSelected(topic: QuizTopic) {
        _state.update { current ->
            val nextNumber = current.questionNumber + 1
            current.copy(
                selectedTopic = topic,
                questionNumber = nextNumber,
                currentQuestion = SubnetQuizEngine.generateQuestion(nextNumber, topic),
                selectedOption = null,
                isChecked = false,
                isCorrect = null
            )
        }
    }

    fun onOptionSelected(option: String) {
        _state.update { current ->
            if (current.isChecked) current else current.copy(selectedOption = option)
        }
    }

    fun checkAnswer() {
        var missedToSave: MissedQuizRecord? = null
        _state.update { current ->
            val chosen = current.selectedOption ?: return@update current
            if (current.isChecked) return@update current
            val correct = chosen == current.currentQuestion.correctAnswer
            if (!correct) {
                missedToSave = MissedQuizRecord(
                    prompt = current.currentQuestion.prompt,
                    chosenAnswer = chosen,
                    correctAnswer = current.currentQuestion.correctAnswer,
                    explanationSteps = current.currentQuestion.explanationSteps,
                    timestampMillis = System.currentTimeMillis()
                )
            }
            current.copy(
                isChecked = true,
                isCorrect = correct,
                attempted = current.attempted + 1,
                score = if (correct) current.score + 1 else current.score,
                streak = if (correct) current.streak + 1 else 0
            )
        }
        missedToSave?.let { record ->
            viewModelScope.launch {
                prefsRepo.recordMissedQuestions(listOf(record))
            }
        }
    }

    fun nextQuestion() {
        _state.update { current ->
            val nextNumber = current.questionNumber + 1
            current.copy(
                questionNumber = nextNumber,
                currentQuestion = SubnetQuizEngine.generateQuestion(nextNumber, current.selectedTopic),
                selectedOption = null,
                isChecked = false,
                isCorrect = null
            )
        }
    }

    fun resetScore() {
        _state.update { current ->
            val nextNumber = current.questionNumber + 1
            current.copy(
                questionNumber = nextNumber,
                currentQuestion = SubnetQuizEngine.generateQuestion(nextNumber, current.selectedTopic),
                selectedOption = null,
                isChecked = false,
                isCorrect = null,
                score = 0,
                attempted = 0,
                streak = 0
            )
        }
    }

    // --- Pro Timed Mock Exam ---

    fun selectExamLength(questionCount: Int) {
        val seconds = if (questionCount >= 20) 600 else 300
        _state.update {
            it.copy(
                mockExam = it.mockExam.copy(
                    questionCount = questionCount,
                    timeLimitSeconds = seconds,
                    remainingSeconds = seconds
                )
            )
        }
    }

    fun startMockExam() {
        timerJob?.cancel()
        val count = _state.value.mockExam.questionCount
        val limit = _state.value.mockExam.timeLimitSeconds
        val generated = (1..count).map { idx ->
            SubnetQuizEngine.generateQuestion(idx, QuizTopic.ALL)
        }
        _state.update {
            it.copy(
                mockExam = MockExamState(
                    phase = ExamPhase.RUNNING,
                    questionCount = count,
                    timeLimitSeconds = limit,
                    remainingSeconds = limit,
                    questions = generated,
                    currentIndex = 0,
                    answers = emptyMap()
                )
            )
        }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val exam = _state.value.mockExam
                if (exam.phase != ExamPhase.RUNNING) break
                if (exam.remainingSeconds <= 1) {
                    finishMockExam(timedOut = true)
                    break
                } else {
                    _state.update { cur ->
                        cur.copy(
                            mockExam = cur.mockExam.copy(
                                remainingSeconds = cur.mockExam.remainingSeconds - 1
                            )
                        )
                    }
                }
            }
        }
    }

    fun selectExamAnswer(option: String) {
        _state.update { current ->
            val exam = current.mockExam
            if (exam.phase != ExamPhase.RUNNING) return@update current
            val updatedAnswers = exam.answers.toMutableMap().apply {
                put(exam.currentIndex, option)
            }
            current.copy(mockExam = exam.copy(answers = updatedAnswers))
        }
    }

    fun nextExamQuestion() {
        _state.update { current ->
            val exam = current.mockExam
            if (exam.currentIndex < exam.questions.lastIndex) {
                current.copy(mockExam = exam.copy(currentIndex = exam.currentIndex + 1))
            } else {
                current
            }
        }
    }

    fun previousExamQuestion() {
        _state.update { current ->
            val exam = current.mockExam
            if (exam.currentIndex > 0) {
                current.copy(mockExam = exam.copy(currentIndex = exam.currentIndex - 1))
            } else {
                current
            }
        }
    }

    fun finishMockExam(timedOut: Boolean = false) {
        timerJob?.cancel()
        val exam = _state.value.mockExam
        if (exam.phase != ExamPhase.RUNNING) return

        val results = exam.questions.mapIndexed { idx, q ->
            ExamAnswerItem(question = q, selectedOption = exam.answers[idx])
        }
        val missed = results.filterNot { it.isCorrect }.map { item ->
            MissedQuizRecord(
                prompt = item.question.prompt,
                chosenAnswer = item.selectedOption ?: "No answer",
                correctAnswer = item.question.correctAnswer,
                explanationSteps = item.question.explanationSteps,
                timestampMillis = System.currentTimeMillis()
            )
        }

        _state.update {
            it.copy(
                mockExam = exam.copy(
                    phase = ExamPhase.FINISHED,
                    results = results,
                    timedOut = timedOut
                )
            )
        }

        if (missed.isNotEmpty()) {
            viewModelScope.launch {
                prefsRepo.recordMissedQuestions(missed)
            }
        }
    }

    fun resetMockExamToSetup() {
        timerJob?.cancel()
        _state.update { current ->
            val count = current.mockExam.questionCount
            val limit = current.mockExam.timeLimitSeconds
            current.copy(
                mockExam = MockExamState(
                    phase = ExamPhase.SETUP,
                    questionCount = count,
                    timeLimitSeconds = limit,
                    remainingSeconds = limit
                )
            )
        }
    }

    fun clearMissedHistory() {
        viewModelScope.launch {
            prefsRepo.clearMissedHistory()
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
