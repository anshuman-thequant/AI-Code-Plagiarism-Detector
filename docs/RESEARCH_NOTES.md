# Research notes and evaluation plan

This document is a planning template, not a report of completed experiments.

## Research question

How effectively can a lightweight token-based baseline identify source-code submission pairs that deserve manual similarity review?

## Hypotheses to test

- Identifier and literal normalization may improve similarity scores for renamed variants.
- Combining token-frequency, n-gram and winnowing signals may rank some modified copies more effectively than any one signal alone.
- Similarity scores may produce false positives on common templates and standard solutions.

## Dataset protocol

Before evaluation, define:
- source and licensing/permission for every submission;
- programming language and assignment/task identifiers;
- positive-pair criteria and negative-pair criteria;
- train/validation/test split if model tuning is introduced;
- duplicate and near-duplicate leakage prevention.

Do not upload private student submissions without authorization. Anonymize names and remove personal data.

## Metrics to report

For a chosen review threshold, calculate:
- true positives, false positives, true negatives, false negatives;
- precision, recall, F1;
- false-positive rate;
- ROC-AUC / PR-AUC if scores and labels support them;
- average pair comparison runtime and memory use.

Report the dataset size, split method, threshold-selection method, confidence intervals where practical, and limitations. Do not invent values.

## Baselines to compare

1. Token-frequency cosine similarity (implemented).
2. Token n-gram Jaccard similarity (implemented).
3. Winnowing fingerprints (implemented).
4. AST similarity (future work; requires language-specific parsers).
5. A learned representation (future work; requires an implemented model and reproducible evaluation).

## Threats to validity

Common assignment templates, shared starter code, short submissions, language-specific syntax, and algorithmically constrained tasks can distort similarity scores. A human reviewer should inspect source context before drawing conclusions.
