package com.example.data.local.database

import androidx.room.withTransaction
import com.example.data.local.entity.AchievementEntity
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CalendarEventType
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.QuestionEntity
import com.example.data.local.entity.QuizEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskPriority

object SampleDataSeeder {

    suspend fun ensureAchievementsSeeded(db: StudySphereDatabase) {
        val achievements = listOf(
            AchievementEntity(
                code = "FIRST_LESSON",
                title = "First Step",
                titleOm = "Tarkaanfii Jalqabaa",
                description = "Complete your very first lesson.",
                descriptionOm = "Barnoota kee isa jalqabaa xumuri.",
                iconName = "auto_stories",
                xpReward = 50,
                targetCount = 1,
                category = "Lessons"
            ),
            AchievementEntity(
                code = "FIVE_LESSONS",
                title = "Knowledge Seeker",
                titleOm = "Barbaadaa Beekumsaa",
                description = "Complete 5 lessons across any subjects.",
                descriptionOm = "Barnoota 5 gosa kamiyyuu keessaa xumuri.",
                iconName = "school",
                xpReward = 150,
                targetCount = 5,
                category = "Lessons"
            ),
            AchievementEntity(
                code = "FIRST_QUIZ",
                title = "Quiz Challenger",
                titleOm = "Qormaata Jalqabe",
                description = "Finish your first interactive quiz.",
                descriptionOm = "Qormaata kee isa jalqabaa xumuri.",
                iconName = "quiz",
                xpReward = 60,
                targetCount = 1,
                category = "Quizzes"
            ),
            AchievementEntity(
                code = "QUIZ_MASTER",
                title = "Sharp Mind",
                titleOm = "Sammuu Qara",
                description = "Score 80% or higher on any quiz.",
                descriptionOm = "Qormaata irratti %80 ykn isaa ol argadhu.",
                iconName = "workspace_premium",
                xpReward = 180,
                targetCount = 80,
                category = "Quizzes"
            ),
            AchievementEntity(
                code = "FIRST_FOCUS",
                title = "Deep Focus",
                titleOm = "Xiyyeeffannoo Gad-fagoo",
                description = "Complete 1 Pomodoro focus session.",
                descriptionOm = "Yeroo xiyyeeffannoo Pomodoro 1 xumuri.",
                iconName = "timer",
                xpReward = 50,
                targetCount = 1,
                category = "Focus"
            ),
            AchievementEntity(
                code = "FIVE_FOCUS",
                title = "Pomodoro Pro",
                titleOm = "Ogeessa Pomodoro",
                description = "Complete 5 Pomodoro focus sessions.",
                descriptionOm = "Yeroo xiyyeeffannoo Pomodoro 5 xumuri.",
                iconName = "bolt",
                xpReward = 200,
                targetCount = 5,
                category = "Focus"
            ),
            AchievementEntity(
                code = "FIRST_NOTE",
                title = "Smart Scribe",
                titleOm = "Barreessaa Qaroome",
                description = "Save 3 study notes in Smart Notes.",
                descriptionOm = "Yaadannoo barnootaa 3 olkaa'i.",
                iconName = "edit_note",
                xpReward = 70,
                targetCount = 3,
                category = "Notes"
            ),
            AchievementEntity(
                code = "TASK_FINISHER",
                title = "Deadline Crusher",
                titleOm = "Mo'ataa Yeroo",
                description = "Complete 3 study tasks on time.",
                descriptionOm = "Hojii barnootaa 3 yeroo isaatti xumuri.",
                iconName = "task_alt",
                xpReward = 90,
                targetCount = 3,
                category = "Tasks"
            ),
            AchievementEntity(
                code = "STREAK_3",
                title = "3-Day Momentum",
                titleOm = "Walitti Fufiinsa Guyyaa 3",
                description = "Maintain a 3-day study streak.",
                descriptionOm = "Walitti fufiinsa guyyaa 3 eegi.",
                iconName = "local_fire_department",
                xpReward = 120,
                targetCount = 3,
                category = "Streaks"
            ),
            AchievementEntity(
                code = "STREAK_7",
                title = "Weekly Scholar",
                titleOm = "Hayyuu Torbanii",
                description = "Maintain a 7-day study streak.",
                descriptionOm = "Walitti fufiinsa guyyaa 7 eegi.",
                iconName = "military_tech",
                xpReward = 350,
                targetCount = 7,
                category = "Streaks"
            )
        )
        db.achievementDao().insertAll(achievements)
    }

    suspend fun seedStudentStarterDataIfEmpty(db: StudySphereDatabase, studentId: Long) {
        if (studentId <= 0L) return
        db.withTransaction {
            ensureAchievementsSeeded(db)
            val existingSubjects = db.subjectDao().countForStudent(studentId)
            if (existingSubjects > 0) return@withTransaction

            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L

            // 1. Mathematics
            val mathId = db.subjectDao().insert(
                SubjectEntity(
                    studentId = studentId,
                    name = "Mathematics",
                    description = "Algebra, Calculus fundamentals, trigonometry, and problem solving.",
                    colorHex = "#8B5CF6",
                    iconName = "calculate",
                    category = "STEM"
                )
            )
            db.lessonDao().insertAll(
                listOf(
                    LessonEntity(
                        subjectId = mathId,
                        title = "Quadratic Equations & Discriminants",
                        summary = "Master factoring, completing the square, and the quadratic formula.",
                        content = "A quadratic equation has the standard form ax² + bx + c = 0 where a ≠ 0.\n\n1. The Quadratic Formula:\nx = (-b ± √(b² - 4ac)) / (2a)\n\n2. Discriminant (Δ = b² - 4ac):\n• Δ > 0: Two distinct real roots.\n• Δ = 0: Exactly one repeated real root.\n• Δ < 0: Two complex conjugate roots.\n\n3. Vertex Form:\ny = a(x - h)² + k, where (h, k) is the vertex of the parabola.",
                        durationMinutes = 25,
                        orderIndex = 1
                    ),
                    LessonEntity(
                        subjectId = mathId,
                        title = "Limits & Derivatives Introduction",
                        summary = "Understand instantaneous rates of change and power rule differentiation.",
                        content = "Calculus begins with limits, describing how a function behaves near an input.\n\n• Derivative Definition:\nf'(x) = lim(h→0) [f(x + h) - f(x)] / h\n\n• Power Rule:\nIf f(x) = xⁿ, then f'(x) = n·xⁿ⁻¹.\n\n• Geometric Meaning:\nThe derivative at x = c equals the slope of the tangent line to the curve at (c, f(c)).",
                        durationMinutes = 30,
                        orderIndex = 2
                    ),
                    LessonEntity(
                        subjectId = mathId,
                        title = "Trigonometric Identities",
                        summary = "Core Pythagorean, reciprocal, and angle-sum identities.",
                        content = "Trigonometric functions relate angles to side ratios in right triangles and coordinates on the unit circle.\n\n• Pythagorean Identity:\nsin²(θ) + cos²(θ) = 1\n\n• Tangent Identity:\ntan(θ) = sin(θ) / cos(θ)\n\n• Double Angle Formula:\nsin(2θ) = 2 sin(θ) cos(θ)\ncos(2θ) = cos²(θ) - sin²(θ)",
                        durationMinutes = 20,
                        orderIndex = 3
                    )
                )
            )
            db.quizDao().createQuizWithQuestions(
                QuizEntity(
                    subjectId = mathId,
                    title = "Mathematics Core Mastery",
                    description = "Test algebra, calculus basics, and trigonometry.",
                    durationMinutes = 5,
                    difficulty = "Intermediate"
                ),
                listOf(
                    QuestionEntity(
                        quizId = 0,
                        prompt = "What does a discriminant Δ = b² - 4ac equal to 0 indicate?",
                        optionA = "Two distinct real roots",
                        optionB = "One repeated real root",
                        optionC = "Two complex roots",
                        optionD = "No solutions exist",
                        correctOptionIndex = 1,
                        explanation = "When b² - 4ac = 0, the ±√Δ term vanishes, producing one repeated real root x = -b / (2a)."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Using the power rule, what is the derivative of f(x) = 3x⁴?",
                        optionA = "12x³",
                        optionB = "3x³",
                        optionC = "12x⁴",
                        optionD = "4x³",
                        correctOptionIndex = 0,
                        explanation = "Multiply by the exponent 4 and reduce the exponent by 1: 3 · 4x³ = 12x³."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Which identity is always true for any angle θ?",
                        optionA = "sin(θ) + cos(θ) = 1",
                        optionB = "sin²(θ) - cos²(θ) = 1",
                        optionC = "sin²(θ) + cos²(θ) = 1",
                        optionD = "tan²(θ) + sin²(θ) = 1",
                        correctOptionIndex = 2,
                        explanation = "From the unit circle equation x² + y² = 1, substituting x = cos(θ) and y = sin(θ) gives sin²(θ) + cos²(θ) = 1."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Solve for x: 2x - 7 = 11",
                        optionA = "2",
                        optionB = "7",
                        optionC = "9",
                        optionD = "18",
                        correctOptionIndex = 2,
                        explanation = "Add 7 to both sides to get 2x = 18, then divide by 2 to find x = 9."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "What is the slope of a line perpendicular to y = 2x + 5?",
                        optionA = "2",
                        optionB = "-2",
                        optionC = "1/2",
                        optionD = "-1/2",
                        correctOptionIndex = 3,
                        explanation = "Perpendicular lines have negative reciprocal slopes: -1 / 2."
                    )
                )
            )

            // 2. Biology
            val bioId = db.subjectDao().insert(
                SubjectEntity(
                    studentId = studentId,
                    name = "Biology",
                    description = "Cell biology, genetics, DNA replication, and human physiology.",
                    colorHex = "#22C55E",
                    iconName = "biotech",
                    category = "Life Sciences"
                )
            )
            db.lessonDao().insertAll(
                listOf(
                    LessonEntity(
                        subjectId = bioId,
                        title = "Cell Organelles & ATP Production",
                        summary = "Explore eukaryotic cell structures and cellular respiration.",
                        content = "Eukaryotic cells organize metabolic work into membrane-bound organelles.\n\n• Mitochondria: Generate ATP via oxidative phosphorylation.\n• Ribosomes: Synthesize proteins by translating mRNA.\n• Golgi Apparatus: Modifies, sorts, and packages proteins.\n• Lysosomes: Break down cellular waste with hydrolytic enzymes.",
                        durationMinutes = 20,
                        orderIndex = 1
                    ),
                    LessonEntity(
                        subjectId = bioId,
                        title = "DNA Replication & Protein Synthesis",
                        summary = "Understand base pairing, transcription, and translation.",
                        content = "Genetic information flows from DNA → RNA → Protein (Central Dogma).\n\n• Base Pairing in DNA: Adenine (A) pairs with Thymine (T); Cytosine (C) pairs with Guanine (G).\n• Transcription: RNA polymerase synthesizes mRNA using a DNA template (Uracil replaces Thymine).\n• Translation: Ribosomes read mRNA codons (3 bases each) to assemble amino acids.",
                        durationMinutes = 25,
                        orderIndex = 2
                    ),
                    LessonEntity(
                        subjectId = bioId,
                        title = "Photosynthesis Pathways",
                        summary = "Light-dependent reactions and the Calvin Cycle.",
                        content = "Plants convert solar energy into chemical energy inside chloroplasts.\n\n• Overall Equation:\n6CO₂ + 6H₂O + Light → C₆H₁₂O₆ + 6O₂\n\n• Thylakoid Membranes: Light reactions split water, release O₂, and make ATP + NADPH.\n• Stroma: The Calvin cycle fixes CO₂ into sugars using ATP and NADPH.",
                        durationMinutes = 20,
                        orderIndex = 3
                    )
                )
            )
            db.quizDao().createQuizWithQuestions(
                QuizEntity(
                    subjectId = bioId,
                    title = "Biology Fundamentals Quiz",
                    description = "Cells, genetics, and photosynthesis checkpoints.",
                    durationMinutes = 5,
                    difficulty = "Beginner"
                ),
                listOf(
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Which organelle is primarily responsible for producing ATP in eukaryotic cells?",
                        optionA = "Golgi apparatus",
                        optionB = "Mitochondrion",
                        optionC = "Lysosome",
                        optionD = "Smooth ER",
                        correctOptionIndex = 1,
                        explanation = "Mitochondria carry out aerobic cellular respiration to synthesize most cellular ATP."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "In RNA, which nitrogenous base replaces Thymine?",
                        optionA = "Cytosine",
                        optionB = "Guanine",
                        optionC = "Uracil",
                        optionD = "Adenine",
                        correctOptionIndex = 2,
                        explanation = "RNA uses Uracil (U) to pair with Adenine instead of Thymine (T)."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Where does the Calvin Cycle occur within a chloroplast?",
                        optionA = "Stroma",
                        optionB = "Outer membrane",
                        optionC = "Thylakoid lumen",
                        optionD = "Nucleolus",
                        correctOptionIndex = 0,
                        explanation = "The light-independent Calvin Cycle takes place in the fluid-filled stroma."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "How many nucleotides form one mRNA codon?",
                        optionA = "2",
                        optionB = "3",
                        optionC = "4",
                        optionD = "6",
                        correctOptionIndex = 1,
                        explanation = "Each mRNA codon consists of a triplet of three nucleotides specifying one amino acid or stop signal."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "What gas is released as a byproduct of the light-dependent reactions of photosynthesis?",
                        optionA = "Carbon dioxide",
                        optionB = "Nitrogen",
                        optionC = "Oxygen",
                        optionD = "Methane",
                        correctOptionIndex = 2,
                        explanation = "Photolysis splits water molecules (H₂O), releasing O₂ gas."
                    )
                )
            )

            // 3. Physics
            val physId = db.subjectDao().insert(
                SubjectEntity(
                    studentId = studentId,
                    name = "Physics",
                    description = "Classical mechanics, Newton's laws, energy conservation, and electromagnetism.",
                    colorHex = "#3B82F6",
                    iconName = "bolt",
                    category = "STEM"
                )
            )
            db.lessonDao().insertAll(
                listOf(
                    LessonEntity(
                        subjectId = physId,
                        title = "Newton's Laws of Motion",
                        summary = "Inertia, F = ma, and action-reaction force pairs.",
                        content = "Isaac Newton's three laws govern classical motion:\n\n1. First Law (Inertia): An object remains at rest or in uniform motion unless acted upon by a net external force.\n2. Second Law: F_net = m · a (Force in Newtons = mass in kg × acceleration in m/s²).\n3. Third Law: Every force exerted by object A on B is matched by an equal and opposite force from B on A.",
                        durationMinutes = 25,
                        orderIndex = 1
                    ),
                    LessonEntity(
                        subjectId = physId,
                        title = "Work, Kinetic & Potential Energy",
                        summary = "Mechanical energy conservation and power formulas.",
                        content = "• Work: W = F · d · cos(θ) (measured in Joules)\n• Kinetic Energy: KE = ½mv²\n• Gravitational Potential Energy: PE = mgh\n• Conservation of Mechanical Energy: In the absence of non-conservative forces like friction, KE_initial + PE_initial = KE_final + PE_final.",
                        durationMinutes = 25,
                        orderIndex = 2
                    ),
                    LessonEntity(
                        subjectId = physId,
                        title = "Ohm's Law & DC Circuits",
                        summary = "Voltage, current, resistance, and series vs. parallel circuits.",
                        content = "• Ohm's Law: V = I · R (Voltage = Current × Resistance)\n• Electrical Power: P = V · I = I²R\n• Series Resistors: R_total = R₁ + R₂ + ...\n• Parallel Resistors: 1/R_total = 1/R₁ + 1/R₂ + ...",
                        durationMinutes = 20,
                        orderIndex = 3
                    )
                )
            )
            db.quizDao().createQuizWithQuestions(
                QuizEntity(
                    subjectId = physId,
                    title = "Physics Mechanics & Circuits",
                    description = "Force, energy, and DC circuit mastery check.",
                    durationMinutes = 5,
                    difficulty = "Intermediate"
                ),
                listOf(
                    QuestionEntity(
                        quizId = 0,
                        prompt = "What net force is required to accelerate a 4 kg object at 3 m/s²?",
                        optionA = "0.75 N",
                        optionB = "7 N",
                        optionC = "12 N",
                        optionD = "24 N",
                        correctOptionIndex = 2,
                        explanation = "By Newton's Second Law, F = m · a = 4 kg × 3 m/s² = 12 N."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "If an object's velocity doubles, what happens to its kinetic energy?",
                        optionA = "It doubles",
                        optionB = "It quadruples",
                        optionC = "It halves",
                        optionD = "It stays constant",
                        correctOptionIndex = 1,
                        explanation = "Since KE = ½mv², doubling v multiplies v² by 4."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Using Ohm's Law, what current flows through a 6 Ω resistor with 18 V across it?",
                        optionA = "3 A",
                        optionB = "12 A",
                        optionC = "24 A",
                        optionD = "108 A",
                        correctOptionIndex = 0,
                        explanation = "I = V / R = 18 V / 6 Ω = 3 A."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "What is the SI unit of mechanical work and energy?",
                        optionA = "Watt",
                        optionB = "Newton",
                        optionC = "Joule",
                        optionD = "Pascal",
                        correctOptionIndex = 2,
                        explanation = "Work and energy are measured in Joules (1 J = 1 N·m)."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "In a series circuit, which quantity is the same through every resistor?",
                        optionA = "Voltage drop",
                        optionB = "Electric current",
                        optionC = "Power dissipated",
                        optionD = "Resistance",
                        correctOptionIndex = 1,
                        explanation = "Because there is only one path in a series loop, the same electric current flows through every component."
                    )
                )
            )

            // 4. Chemistry
            val chemId = db.subjectDao().insert(
                SubjectEntity(
                    studentId = studentId,
                    name = "Chemistry",
                    description = "Atomic structure, periodic trends, stoichiometry, and acid-base reactions.",
                    colorHex = "#22D3EE",
                    iconName = "science",
                    category = "STEM"
                )
            )
            db.lessonDao().insertAll(
                listOf(
                    LessonEntity(
                        subjectId = chemId,
                        title = "Atomic Structure & Periodic Trends",
                        summary = "Protons, neutrons, electron shells, and electronegativity.",
                        content = "Atoms consist of a dense nucleus (protons + neutrons) surrounded by quantized electron orbitals.\n\n• Atomic Number (Z): Number of protons.\n• Valence Electrons: Outer-shell electrons governing chemical bonding.\n• Periodic Trends: Atomic radius increases down a group and decreases left-to-right across a period; electronegativity increases left-to-right and up a group.",
                        durationMinutes = 20,
                        orderIndex = 1
                    ),
                    LessonEntity(
                        subjectId = chemId,
                        title = "Chemical Bonding & Polarity",
                        summary = "Ionic, covalent, metallic bonds, and molecular polarity.",
                        content = "• Ionic Bonds: Electrostatic attraction after electron transfer between metals and nonmetals.\n• Covalent Bonds: Shared electron pairs between nonmetals.\n• Polarity: Unequal sharing due to electronegativity differences creates partial charges (δ+ and δ-), as in H₂O.",
                        durationMinutes = 22,
                        orderIndex = 2
                    ),
                    LessonEntity(
                        subjectId = chemId,
                        title = "Acids, Bases & the pH Scale",
                        summary = "Brønsted-Lowry definitions and logarithmic pH calculations.",
                        content = "• Brønsted-Lowry Acid: Proton (H⁺) donor.\n• Brønsted-Lowry Base: Proton (H⁺) acceptor.\n• pH = -log₁₀[H⁺]\n• Scale at 25°C: pH < 7 is acidic, pH = 7 is neutral, pH > 7 is basic.",
                        durationMinutes = 18,
                        orderIndex = 3
                    )
                )
            )
            db.quizDao().createQuizWithQuestions(
                QuizEntity(
                    subjectId = chemId,
                    title = "Chemistry Essentials Quiz",
                    description = "Atoms, bonding, and pH mastery.",
                    durationMinutes = 5,
                    difficulty = "Intermediate"
                ),
                listOf(
                    QuestionEntity(
                        quizId = 0,
                        prompt = "What determines the identity of a chemical element?",
                        optionA = "Number of neutrons",
                        optionB = "Number of protons",
                        optionC = "Atomic mass",
                        optionD = "Total electrons in an ion",
                        correctOptionIndex = 1,
                        explanation = "The atomic number (number of protons) uniquely defines every element."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "A solution with pH 3 compared to pH 5 is how many times more acidic?",
                        optionA = "2 times",
                        optionB = "10 times",
                        optionC = "100 times",
                        optionD = "1000 times",
                        correctOptionIndex = 2,
                        explanation = "Because pH is base-10 logarithmic, a difference of 2 pH units equals 10² = 100 times higher [H⁺]."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Which type of bond involves sharing pairs of electrons between nonmetals?",
                        optionA = "Ionic bond",
                        optionB = "Covalent bond",
                        optionC = "Metallic bond",
                        optionD = "Hydrogen bond",
                        correctOptionIndex = 1,
                        explanation = "Covalent bonds form when atoms share one or more pairs of valence electrons."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Which element has the highest electronegativity on the Pauling scale?",
                        optionA = "Oxygen",
                        optionB = "Chlorine",
                        optionC = "Fluorine",
                        optionD = "Neon",
                        correctOptionIndex = 2,
                        explanation = "Fluorine (top right excluding noble gases) has the highest electronegativity (~3.98)."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "What is the approximate value of Avogadro's number (particles per mole)?",
                        optionA = "6.022 × 10²³",
                        optionB = "3.14 × 10⁸",
                        optionC = "9.81 × 10²",
                        optionD = "1.60 × 10⁻¹⁹",
                        correctOptionIndex = 0,
                        explanation = "One mole contains 6.022 × 10²³ representative particles."
                    )
                )
            )

            // 5. English
            val engId = db.subjectDao().insert(
                SubjectEntity(
                    studentId = studentId,
                    name = "English",
                    description = "Academic writing, rhetoric, grammar precision, and critical reading.",
                    colorHex = "#F59E0B",
                    iconName = "translate",
                    category = "Humanities"
                )
            )
            db.lessonDao().insertAll(
                listOf(
                    LessonEntity(
                        subjectId = engId,
                        title = "Thesis Statements & Essay Structure",
                        summary = "Craft arguable claims and cohesive topic sentences.",
                        content = "Strong academic essays balance clarity with evidence:\n\n• Thesis Statement: States a specific, debatable claim + line of reasoning.\n• PEEL Paragraph Method: Point, Evidence, Explanation, Link.\n• Transitions: Connect ideas logically using contrast (however, conversely) or cause (therefore, consequently).",
                        durationMinutes = 20,
                        orderIndex = 1
                    ),
                    LessonEntity(
                        subjectId = engId,
                        title = "Active Voice & Concise Grammar",
                        summary = "Eliminate wordiness and master clause punctuation.",
                        content = "• Active Voice: Subject performs the action ('The researcher analyzed the data') rather than passive ('The data was analyzed').\n• Semicolons: Join two closely related independent clauses.\n• Parallelism: Keep items in a series in matching grammatical form.",
                        durationMinutes = 18,
                        orderIndex = 2
                    ),
                    LessonEntity(
                        subjectId = engId,
                        title = "Rhetorical Appeals: Ethos, Pathos, Logos",
                        summary = "Analyze persuasive techniques in speeches and texts.",
                        content = "• Ethos: Credibility, authority, and trustworthiness of the speaker.\n• Pathos: Emotional resonance and vivid storytelling.\n• Logos: Logical reasoning, statistics, and structured evidence.",
                        durationMinutes = 15,
                        orderIndex = 3
                    )
                )
            )
            db.quizDao().createQuizWithQuestions(
                QuizEntity(
                    subjectId = engId,
                    title = "English Rhetoric & Grammar",
                    description = "Writing craft, punctuation, and rhetorical strategies.",
                    durationMinutes = 4,
                    difficulty = "Beginner"
                ),
                listOf(
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Which rhetorical appeal relies primarily on facts, data, and logical reasoning?",
                        optionA = "Ethos",
                        optionB = "Pathos",
                        optionC = "Logos",
                        optionD = "Anaphora",
                        correctOptionIndex = 2,
                        explanation = "Logos appeals to logic through structured arguments, evidence, and data."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Which sentence uses active voice?",
                        optionA = "The experiment was completed by the students.",
                        optionB = "The students completed the experiment.",
                        optionC = "The report had been written carefully.",
                        optionD = "Mistakes were made during the trial.",
                        correctOptionIndex = 1,
                        explanation = "'The students completed the experiment' places the actor as the grammatical subject."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "When should a semicolon (;) be used?",
                        optionA = "Before every coordinating conjunction",
                        optionB = "To join two closely related independent clauses",
                        optionC = "After a greeting in a formal letter",
                        optionD = "Inside every prepositional phrase",
                        correctOptionIndex = 1,
                        explanation = "A semicolon links two independent clauses that are closely connected in thought."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "Which sentence demonstrates correct parallel structure?",
                        optionA = "She likes reading, writing, and to run.",
                        optionB = "She likes to read, writing, and running.",
                        optionC = "She likes reading, writing, and running.",
                        optionD = "She likes read, write, and running.",
                        correctOptionIndex = 2,
                        explanation = "All three items use gerunds (reading, writing, running), preserving parallelism."
                    ),
                    QuestionEntity(
                        quizId = 0,
                        prompt = "What is the main role of a thesis statement?",
                        optionA = "To list every bibliography source",
                        optionB = "To present the central debatable claim of an essay",
                        optionC = "To define dictionary terms in the conclusion",
                        optionD = "To summarize only the final paragraph",
                        correctOptionIndex = 1,
                        explanation = "A thesis statement anchors the essay with a specific, arguable central claim."
                    )
                )
            )

            // Starter Smart Notes
            db.noteDao().insert(
                NoteEntity(
                    studentId = studentId,
                    subjectId = mathId,
                    title = "Quadratic Formula & Vertex Quick Sheet",
                    content = "Discriminant Δ = b² - 4ac\n• Δ > 0 → 2 real roots\n• Δ = 0 → 1 repeated root\n• Δ < 0 → complex roots\nVertex: h = -b/(2a), k = f(h)",
                    isPinned = true,
                    category = "Mathematics",
                    createdAt = now - 3600_000L,
                    updatedAt = now - 3600_000L
                )
            )
            db.noteDao().insert(
                NoteEntity(
                    studentId = studentId,
                    subjectId = physId,
                    title = "Mechanics Energy Equations",
                    content = "KE = 1/2 m v²\nPE = m g h\nWork = F · d · cos(θ)\nAlways check units (kg, m, s, J) before substituting!",
                    isPinned = false,
                    category = "Physics",
                    createdAt = now - 7200_000L,
                    updatedAt = now - 7200_000L
                )
            )

            // Starter Tasks
            db.taskDao().insert(
                TaskEntity(
                    studentId = studentId,
                    subjectId = mathId,
                    title = "Complete Calculus Limits Practice",
                    description = "Solve exercises 1-10 on power rule derivatives.",
                    dueAtMillis = now + dayMs,
                    priority = TaskPriority.HIGH.name
                )
            )
            db.taskDao().insert(
                TaskEntity(
                    studentId = studentId,
                    subjectId = bioId,
                    title = "Review DNA Replication Diagram",
                    description = "Memorize leading vs lagging strand enzymes.",
                    dueAtMillis = now + 2 * dayMs,
                    priority = TaskPriority.MEDIUM.name
                )
            )

            // Starter Calendar Events
            db.calendarEventDao().insert(
                CalendarEventEntity(
                    studentId = studentId,
                    title = "Mathematics Focus Block",
                    description = "25-minute Pomodoro session on Trigonometric Identities.",
                    eventType = CalendarEventType.STUDY_SESSION.name,
                    startMillis = now + 3 * 3600_000L,
                    endMillis = now + 4 * 3600_000L,
                    reminderEnabled = true,
                    subjectName = "Mathematics"
                )
            )
            db.calendarEventDao().insert(
                CalendarEventEntity(
                    studentId = studentId,
                    title = "Physics Mechanics Quiz Prep",
                    description = "Review Newton's Laws and Energy Conservation.",
                    eventType = CalendarEventType.EXAM.name,
                    startMillis = now + 3 * dayMs,
                    endMillis = now + 3 * dayMs + 3600_000L,
                    reminderEnabled = true,
                    subjectName = "Physics"
                )
            )

            db.activityLogDao().insert(
                ActivityLogEntity(
                    studentId = studentId,
                    type = "WELCOME",
                    title = "Joined StudySphere 2.0 offline workspace",
                    xpDelta = 0,
                    timestamp = now
                )
            )
        }
    }
}
