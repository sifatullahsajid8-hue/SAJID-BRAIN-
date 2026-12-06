package com.sajid.neuraluniverse.data

data class Structure(
    val id: String,
    val name: String,
    val category: String,
    val location: String,
    val function: String,
    val connections: String,
    val reference: String,
    val relationships: String = "",
    val pashtoName: String? = null
)

data class Pathway(
    val name: String,
    val function: String,
    val stations: List<String>,
    val note: String
)

data class Lesson(val id: String, val title: String, val level: String, val summary: String)

data class CranialNerve(
    val number: Int,
    val name: String,
    val type: String,
    val function: String,
    val origin: String
)

data class Question(
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String
)

val structures = listOf(
    Structure("frontal", "Frontal lobe", "Cerebrum", "Anterior cerebral hemisphere.", "Supports voluntary motor control, executive processes, and aspects of speech production.", "Precentral gyrus, premotor areas, prefrontal networks, and language-dominant inferior frontal cortex.", "OpenStax Anatomy & Physiology 2e, ch. 14; Blumenfeld, Neuroanatomy through Clinical Cases.", "Joins the parietal lobe at the central sulcus and lies superior to the temporal lobe across the lateral sulcus."),
    Structure("parietal", "Parietal lobe", "Cerebrum", "Posterior to the central sulcus and superior to the lateral sulcus.", "Integrates somatic sensory information and contributes to spatial attention.", "Postcentral gyrus and association cortex; receives thalamocortical sensory input.", "OpenStax Anatomy & Physiology 2e, ch. 14.", "Posterior to the frontal lobe, anterior to the occipital lobe, and superior to the temporal lobe."),
    Structure("temporal", "Temporal lobe", "Cerebrum", "Inferior to the lateral sulcus on each hemisphere.", "Contributes to auditory processing, language comprehension, and memory.", "Auditory cortex, medial temporal structures, and association networks.", "OpenStax Anatomy & Physiology 2e, ch. 14; Blumenfeld, Neuroanatomy through Clinical Cases.", "Separated from frontal and parietal cortex by the lateral sulcus; the medial temporal region contains the hippocampal formation."),
    Structure("occipital", "Occipital lobe", "Cerebrum", "Posterior pole of each cerebral hemisphere.", "Contains primary and association visual cortex.", "Visual cortex receives input relayed through the lateral geniculate nucleus.", "OpenStax Anatomy & Physiology 2e, ch. 14.", "Posterior to the parietal and temporal lobes; the calcarine sulcus is on its medial surface."),
    Structure("cerebellum", "Cerebellum", "Cerebellum", "Posterior cranial fossa, dorsal to the pons and medulla.", "Contributes to movement coordination, balance, and motor learning.", "Communicates with brainstem and thalamus through cerebellar peduncles.", "OpenStax Anatomy & Physiology 2e, ch. 14.", "Posterior to the brainstem and inferior to the cerebral hemispheres; attached to the brainstem by cerebellar peduncles."),
    Structure("brainstem", "Brainstem", "Brainstem", "Between the diencephalon and spinal cord; includes midbrain, pons, and medulla.", "Contains major ascending and descending pathways and nuclei supporting essential functions.", "Continuous with spinal cord and connected to cerebellum via peduncles.", "OpenStax Anatomy & Physiology 2e, ch. 14."),
    Structure("hippocampus", "Hippocampus", "Limbic system", "Medial temporal lobe.", "Important for formation and consolidation of declarative memories and spatial navigation.", "Entorhinal cortex and fornix-linked limbic circuits.", "OpenStax Anatomy & Physiology 2e, ch. 14; Blumenfeld, Neuroanatomy through Clinical Cases.", "Forms part of the medial temporal lobe and lies adjacent to the amygdala and parahippocampal region."),
    Structure("thalamus", "Thalamus", "Diencephalon", "Paired gray-matter structures bordering the third ventricle.", "Relays and modulates many sensory and motor signals to the cerebral cortex.", "Corticothalamic loops and modality-specific nuclei.", "OpenStax Anatomy & Physiology 2e, ch. 14.", "The paired thalami lie on either side of the third ventricle, superior to the hypothalamus."),
    Structure("amygdala", "Amygdala", "Limbic system", "Anterior medial temporal lobe.", "Participates in processing emotional salience and associative learning.", "Connected with hippocampus, hypothalamus, and prefrontal regions.", "OpenStax Anatomy & Physiology 2e, ch. 14.", "Anterior to the hippocampus in the medial temporal lobe; connected with hippocampal and hypothalamic regions."),
    Structure("corpus-callosum", "Corpus callosum", "Cerebrum", "Midline white-matter commissure connecting the cerebral hemispheres.", "Enables interhemispheric communication.", "Connects homologous and other cortical areas across hemispheres.", "OpenStax Anatomy & Physiology 2e, ch. 14.", "A midline commissure deep to the cerebral cortex, arching above the lateral ventricles."),
    Structure("insula", "Insula", "Cerebrum", "Deep within the lateral sulcus, covered by frontal, parietal, and temporal opercula.", "Participates in taste, interoception, and integration of sensory and affective information.", "Connected with frontal, temporal, limbic, and autonomic networks.", "OpenStax Anatomy & Physiology 2e, ch. 14; Blumenfeld, Neuroanatomy through Clinical Cases.", "Buried in the lateral sulcus and covered by adjacent cortical opercula."),
    Structure("midbrain", "Midbrain", "Brainstem", "Upper brainstem between the diencephalon and pons.", "Supports eye-movement and visual/auditory reflex pathways, arousal, and motor circuitry.", "Contains ascending and descending pathways; connected with thalamus, cerebellum, and pons.", "OpenStax Anatomy & Physiology 2e, ch. 14; Blumenfeld, Neuroanatomy through Clinical Cases.", "The rostral brainstem segment, continuous with the diencephalon above and pons below."),
    Structure("pons", "Pons", "Brainstem", "Between the midbrain and medulla; anterior to the cerebellum.", "Contains cranial-nerve nuclei and pathways and relays signals between cerebrum and cerebellum.", "Pontine nuclei project to cerebellum; long tracts pass through to and from medulla.", "OpenStax Anatomy & Physiology 2e, ch. 14; Blumenfeld, Neuroanatomy through Clinical Cases.", "The middle brainstem segment, between midbrain and medulla, ventral to the cerebellum."),
    Structure("medulla", "Medulla oblongata", "Brainstem", "Caudal brainstem, continuous with the spinal cord and inferior to the pons.", "Contains autonomic and cranial-nerve nuclei and the pyramidal decussation.", "Ascending and descending tracts continue between spinal cord and rostral brainstem; connected to cerebellum.", "OpenStax Anatomy & Physiology 2e, ch. 14; Blumenfeld, Neuroanatomy through Clinical Cases.", "The lowest brainstem segment, below the pons and above the spinal cord."),
    Structure("hypothalamus", "Hypothalamus", "Diencephalon", "Inferior to the thalamus, forming the floor and lower walls of the third ventricle.", "Coordinates homeostatic, autonomic, and endocrine functions.", "Communicates with pituitary, brainstem autonomic centers, and limbic structures.", "OpenStax Anatomy & Physiology 2e, ch. 14; Blumenfeld, Neuroanatomy through Clinical Cases.", "Forms the ventral diencephalon below the thalamus and is continuous with the pituitary through the infundibulum."),
    Structure("basal-ganglia", "Basal ganglia (modeled nuclei)", "Basal ganglia", "Deep cerebral nuclei; this model groups the caudate nucleus, putamen, and globus pallidus.", "Participates in movement selection, motor learning, and action-related circuits.", "Cortico-striato-pallido-thalamo-cortical loops; this model does not include every basal ganglia component.", "OpenStax Anatomy & Physiology 2e, ch. 14; Blumenfeld, Neuroanatomy through Clinical Cases.", "The displayed group comprises the caudate, putamen, and globus pallidus; substantia nigra and subthalamic nucleus are not part of this mesh.")
)

val pathways = listOf(
    Pathway("Corticospinal tract", "Voluntary motor control, especially skilled distal movement.", listOf("Primary motor and premotor cortex", "Corona radiata and posterior limb of internal capsule", "Cerebral peduncle → pons → medullary pyramids", "Most fibers decussate at the caudal medulla", "Lateral corticospinal tract → spinal motor circuits"), "A smaller anterior corticospinal component descends uncrossed initially and often crosses near its spinal level of termination."),
    Pathway("Spinothalamic pathway", "Pain, temperature, and aspects of crude touch.", listOf("Peripheral receptor → dorsal root ganglion", "Dorsal horn of spinal cord", "Second-order axons cross in the anterior white commissure", "Ascend contralaterally in the anterolateral system", "VPL thalamus → primary somatosensory cortex"), "The level and route vary by modality and subpathway; this sequence is an educational overview."),
    Pathway("Dorsal column–medial lemniscus", "Discriminative touch, vibration, and conscious proprioception.", listOf("Peripheral receptor → dorsal root ganglion", "Ascend ipsilaterally in fasciculus gracilis or cuneatus", "Synapse in gracile or cuneate nucleus in caudal medulla", "Internal arcuate fibers decussate → medial lemniscus", "VPL thalamus → primary somatosensory cortex"), "Fasciculus gracilis carries lower-body input; fasciculus cuneatus carries upper-body input."),
    Pathway("Visual pathway", "Transmission of retinal visual information.", listOf("Retinal ganglion cells", "Optic nerve", "Optic chiasm: nasal retinal fibers cross", "Optic tract → lateral geniculate nucleus", "Optic radiations → primary visual cortex"), "Each optic tract carries information about the opposite visual field; this is a simplified central pathway."),
    Pathway("Auditory pathway", "Central processing of sound.", listOf("Cochlea → spiral ganglion", "Cochlear nuclei", "Bilateral projections through brainstem auditory pathways", "Inferior colliculus → medial geniculate nucleus", "Auditory radiations → primary auditory cortex"), "Auditory projections become bilateral early; the pathway has multiple parallel connections."),
    Pathway("Olfactory pathway", "Detection and central processing of odorants.", listOf("Olfactory receptor neurons", "Olfactory bulb glomeruli", "Mitral and tufted cell axons in olfactory tract", "Primary olfactory cortical regions"), "Primary olfactory input reaches cortex without an obligatory first relay through the thalamus.")
)

val lessons = listOf(
    Lesson("organization", "Organization of the nervous system", "Beginner", "An overview of central and peripheral nervous system organization."),
    Lesson("neurons", "Neurons and glia", "Beginner", "Cell types, signaling, and support in nervous tissue."),
    Lesson("membrane", "Resting membrane potential", "Intermediate", "Ionic gradients and membrane permeability."),
    Lesson("synapses", "Synaptic transmission", "Intermediate", "Electrical and chemical communication between cells."),
    Lesson("cortex", "Cerebral cortex", "Beginner", "Lobes, cortical areas, and functional networks."),
    Lesson("sensory", "Somatic sensory systems", "Intermediate", "Ascending pathways and sensory processing."),
    Lesson("motor", "Motor systems", "Intermediate", "Descending pathways and movement control."),
    Lesson("autonomic", "Autonomic nervous system", "Intermediate", "Sympathetic and parasympathetic organization."),
    Lesson("sleep", "Sleep and consciousness", "Advanced", "Neural systems associated with sleep and arousal."),
    Lesson("memory", "Memory and learning", "Advanced", "Distributed circuits involved in learning and memory."),
    Lesson("neurotransmitters", "Neurotransmitters", "Intermediate", "Major transmitter systems and their broad roles."),
    Lesson("circulation", "Cerebral circulation", "Intermediate", "Arterial supply and venous drainage overview.")
)

val cranialNerves = listOf(
    CranialNerve(1, "Olfactory", "Sensory", "Smell.", "Olfactory epithelium to olfactory bulb."),
    CranialNerve(2, "Optic", "Sensory", "Vision.", "Retina to optic chiasm and tract."),
    CranialNerve(3, "Oculomotor", "Motor", "Most extraocular movements, eyelid elevation, and parasympathetic pupil constriction.", "Ventral midbrain."),
    CranialNerve(4, "Trochlear", "Motor", "Innervates the superior oblique muscle.", "Dorsal midbrain; fibers decussate."),
    CranialNerve(5, "Trigeminal", "Mixed", "Facial somatic sensation and muscles of mastication.", "Pons; ophthalmic, maxillary, and mandibular divisions."),
    CranialNerve(6, "Abducens", "Motor", "Innervates the lateral rectus muscle.", "Pontomedullary junction."),
    CranialNerve(7, "Facial", "Mixed", "Facial expression; taste from anterior two-thirds of tongue; selected glandular functions.", "Pontomedullary junction; internal acoustic meatus and facial canal."),
    CranialNerve(8, "Vestibulocochlear", "Sensory", "Hearing and balance.", "Inner ear to pontomedullary junction."),
    CranialNerve(9, "Glossopharyngeal", "Mixed", "Taste and sensation from posterior tongue; pharyngeal and selected visceral functions.", "Medulla; exits via jugular foramen."),
    CranialNerve(10, "Vagus", "Mixed", "Pharyngeal and laryngeal functions and parasympathetic visceral output.", "Medulla; exits via jugular foramen."),
    CranialNerve(11, "Accessory", "Motor", "Innervates sternocleidomastoid and trapezius.", "Spinal roots enter the skull via foramen magnum and exit via jugular foramen."),
    CranialNerve(12, "Hypoglossal", "Motor", "Most tongue movements.", "Medulla; exits via hypoglossal canal.")
)

val questions = listOf(
    Question("Neuroanatomy", "Which lobe contains the primary visual cortex?", listOf("Frontal", "Parietal", "Temporal", "Occipital"), 3, "The primary visual cortex is located in the occipital lobe."),
    Question("Neuroanatomy", "Where do most corticospinal fibers decussate?", listOf("Midbrain", "Caudal medulla", "Pons", "Cervical spinal cord"), 1, "Most corticospinal fibers cross at the pyramidal decussation in the caudal medulla."),
    Question("Neuroanatomy", "Which structure is part of the diencephalon?", listOf("Thalamus", "Cerebellum", "Pons", "Caudate nucleus"), 0, "The thalamus is a major component of the diencephalon."),
    Question("Neuroanatomy", "Which cranial nerve carries the primary sense of smell?", listOf("II Optic", "I Olfactory", "V Trigeminal", "VIII Vestibulocochlear"), 1, "Cranial nerve I is the olfactory nerve."),
    Question("Neurophysiology", "Which pathway carries vibration and discriminative touch from the body?", listOf("Spinothalamic", "Dorsal column–medial lemniscus", "Corticospinal", "Optic tract"), 1, "The dorsal column–medial lemniscus system carries vibration, discriminative touch, and conscious proprioception."),
    Question("Neuroanatomy", "Which cranial nerve innervates the lateral rectus muscle?", listOf("III Oculomotor", "IV Trochlear", "VI Abducens", "VII Facial"), 2, "The abducens nerve (CN VI) innervates the lateral rectus."),
    Question("Neuroanatomy", "The hippocampus is located in which region?", listOf("Medial temporal lobe", "Occipital pole", "Pons", "Cerebellar vermis"), 0, "The hippocampus is a medial temporal lobe structure."),
    Question("Neurophysiology", "Which statement about the visual pathway is correct?", listOf("All optic nerve fibers cross", "Nasal retinal fibers cross at the optic chiasm", "The optic tract ends in the cerebellum", "The optic nerve originates in the thalamus"), 1, "Nasal retinal fibers cross at the optic chiasm; temporal retinal fibers generally remain ipsilateral.")
)

fun calculateScore(selectedAnswers: List<Int>, items: List<Question>): Int =
    selectedAnswers.zip(items).count { (selected, question) ->
        selected in question.options.indices && selected == question.answerIndex
    }
