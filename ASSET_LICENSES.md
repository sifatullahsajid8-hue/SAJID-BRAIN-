# Asset licenses and scientific sources

## 3D brain model

- **Bundled asset:** `app/src/main/assets/brain.glb` (5,007,360 bytes; 258,482 triangles; 15 separately selectable anatomical region IDs).
- **Source:** BodyParts3D, Release 4.0, the Database Center for Life Science (DBCLS), Research Organization of Information and Systems. The source database describes a 3D anatomical model of an adult human male. Brain lobes and insula were mapped from its PART-OF tree; the cerebellum and deep structures were mapped from its IS-A tree.
- **Mesh downloads:** [`partof_BP3D_4.0_obj_99.zip`](https://dbarchive.biosciencedbc.jp/data/bodyparts3d/LATEST/partof_BP3D_4.0_obj_99.zip) and [`isa_BP3D_4.0_obj_99.zip`](https://dbarchive.biosciencedbc.jp/data/bodyparts3d/LATEST/isa_BP3D_4.0_obj_99.zip). The source data pages describe element-specific Wavefront OBJ meshes and the anatomical-concept database: [PART-OF meshes](https://dbarchive.biosciencedbc.jp/en/bodyparts3d/data-8.html), [IS-A meshes](https://dbarchive.biosciencedbc.jp/en/bodyparts3d/data-7.html), [database description](https://dbarchive.biosciencedbc.jp/en/bodyparts3d/desc.html).
- **Creator / attribution:** The database record lists Kousaku Okubo, DBCLS, as creator. The related paper is Mitsuhashi N, Fujieda K, Tamura T, Kawamoto S, Takagi T, and Okubo K, “BodyParts3D: 3D structure database for anatomical concepts,” *Nucleic Acids Research* (2009), [doi:10.1093/nar/gkn613](https://doi.org/10.1093/nar/gkn613).
- **License:** [Creative Commons Attribution 4.0 International (CC BY 4.0)](https://creativecommons.org/licenses/by/4.0/). The [DBCLS license page](https://dbarchive.biosciencedbc.jp/en/bodyparts3d/lic.html), last updated 2025-02-27, explicitly permits redistribution of the data and distribution of derivative works subject to attribution. CC BY 4.0 permits commercial use. Attribution required by DBCLS: **“BodyParts3D, © The Database Center for Life Science licensed under CC Attribution 4.0 International”.**
- **Bundled modifications:** `tools/build_brain_asset.py` selects the documented FMA anatomical concepts, combines the source element meshes belonging to each concept, groups left/right counterparts under one structure ID where applicable, converts the source OBJ meshes to a static GLB, converts the source Z-up coordinate basis to Y-up, recenters and uniformly scales the geometry, and adjusts triangle winding and normals for the axis conversion. It does not synthesize missing anatomy, add textures, or claim scan-derived geometry. The GLB metadata and this file retain the required attribution.
- **Selectable regions:** frontal, parietal, temporal, occipital, insula, cerebellum, midbrain, pons, medulla oblongata, thalamus, hypothalamus, hippocampus, amygdala, corpus callosum, and a grouped basal-ganglia mesh (caudate nucleus, putamen, and globus pallidus). Bilateral counterparts share one selection ID. The three brainstem subdivisions are selectable; there is no separate overlapping whole-brainstem selection.
- **Attribution in the app:** The in-app structure information cites OpenStax *Anatomy & Physiology 2e* and Blumenfeld *Neuroanatomy through Clinical Cases* as applicable. The GLB and this document carry the model attribution. No Pashto anatomical translation is included unless independently verified.

The source is an anatomical CAD model, not an individual MRI/CT reconstruction or a clinical atlas. Its source page describes geometry and anatomical concepts but does not establish clinical validation. The bundled geometry has not been independently reviewed by a neuroanatomist.

## Educational content references

Content summaries are paraphrases for education, not copied textbook passages. The main baseline reference is:

- OpenStax, *Anatomy and Physiology 2e*, Rice University, CC BY 4.0, https://openstax.org/details/books/anatomy-and-physiology-2e (particularly the nervous-system chapters).
- Blumenfeld, H. *Neuroanatomy through Clinical Cases*, Oxford University Press. Used as a bibliographic reference for general neuroanatomical terminology; no textbook text or figures are included.

The bundled content gives broad references, not claim-level citations. Content requires expert review before use as a professional clinical education source. Pashto scientific translations have not been independently reviewed.

## Other assets

The app icon is an original vector drawable in `app/src/main/res/drawable/ic_sajid.xml`. There are no bundled external fonts, photographs, or diagrams.
