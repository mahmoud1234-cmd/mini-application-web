package com.example.mini_application_web.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

import org.springframework.stereotype.Service;

import com.example.mini_application_web.domain.Entrepreneur;
import com.example.mini_application_web.domain.EntrepreneurRepository;

@Service
public class RevenueAnalysisService {

    private static final BigDecimal OUTLIER_RATIO = BigDecimal.valueOf(5);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final MathContext MC = MathContext.DECIMAL64;

    private final EntrepreneurRepository repository;

    public RevenueAnalysisService(EntrepreneurRepository repository) {
        this.repository = repository;
    }

    public RevenueReport buildReport() {
        List<EntrepreneurResult> results = repository.findAll().stream().map(this::analyse).toList();
        return new RevenueReport(results, summarise(results));
    }

    private EntrepreneurResult analyse(Entrepreneur e) {
        boolean hasBoth = e.start() != null && e.end() != null;
        BigDecimal absoluteChange = hasBoth ? e.end().subtract(e.start()) : null;

        EvolutionStatus status;
        BigDecimal evolution = null;
        if (!hasBoth) {
            status = EvolutionStatus.NOT_COMPUTABLE_MISSING_DATA;
        } else if (e.start().signum() == 0) {
            status = EvolutionStatus.NOT_COMPUTABLE_ZERO_START;
        } else {
            status = EvolutionStatus.COMPUTED;
            evolution = percentChange(e.start(), e.end());
        }

        return new EntrepreneurResult(e.id(), e.name(), e.start(), e.mid(), e.end(),
                absoluteChange, evolution, status, hasBoth, detectIssues(e));
    }

    private List<DataIssue> detectIssues(Entrepreneur e) {
        List<DataIssue> issues = new ArrayList<>();

        if (e.start() == null) {
            issues.add(new DataIssue(IssueType.MISSING_START, Severity.WARNING,
                    "Pas de chiffre au démarrage : on ne peut pas calculer d'évolution, "
                            + "et ses chiffres ne sont pas comptés dans le total du groupe."));
        }
        if (e.mid() == null) {
            issues.add(new DataIssue(IssueType.MISSING_MID, Severity.INFO,
                    "Pas de chiffre à mi-parcours. Cela ne change rien au calcul, "
                            + "qui compare seulement le démarrage et la fin."));
        }
        if (e.end() == null) {
            issues.add(new DataIssue(IssueType.MISSING_END, Severity.WARNING,
                    "Pas de chiffre à la fin du programme : on ne peut pas calculer d'évolution. "
                            + "Rien n'a été estimé à la place, et ses chiffres ne sont pas comptés dans le total du groupe."));
        }
        if (e.start() != null && e.start().signum() == 0) {
            issues.add(new DataIssue(IssueType.ZERO_START, Severity.WARNING,
                    "Chiffre d'affaires de 0 TND au démarrage : un pourcentage n'a pas de sens ici (division par zéro), "
                            + "on donne donc l'écart en dinars. Ses chiffres sont bien comptés dans le total du groupe."));
        }

        List<BigDecimal> known = new ArrayList<>();
        for (BigDecimal value : new BigDecimal[] { e.start(), e.mid(), e.end() }) {
            if (value != null) {
                known.add(value);
            }
        }

        for (int i = 1; i < known.size(); i++) {
            BigDecimal prev = known.get(i - 1);
            BigDecimal next = known.get(i);
            if (prev.signum() <= 0) {
                continue;
            }
            BigDecimal ratio = next.divide(prev, MC);
            boolean jumpUp = ratio.compareTo(OUTLIER_RATIO) >= 0;
            boolean jumpDown = next.signum() > 0 && BigDecimal.ONE.divide(ratio, MC).compareTo(OUTLIER_RATIO) >= 0;
            if (jumpUp || jumpDown) {
                String factor = jumpUp ? "×" + format(ratio.setScale(1, RoundingMode.HALF_UP))
                        : "÷" + format(BigDecimal.ONE.divide(ratio, MC).setScale(1, RoundingMode.HALF_UP));
                issues.add(new DataIssue(IssueType.OUTLIER_JUMP, Severity.WARNING,
                        "Le chiffre passe de " + format(prev) + " à " + format(next) + " TND (" + factor
                                + ") d'une étape à l'autre. C'est inhabituel, à vérifier : "
                                + "ce peut être une erreur de saisie. Cette valeur pèse beaucoup sur le résultat du groupe."));
                break;
            }
        }

        if (known.size() == 3 && known.get(1).compareTo(known.get(0)) < 0 && known.get(2).compareTo(known.get(1)) < 0) {
            issues.add(new DataIssue(IssueType.CONTINUOUS_DECLINE, Severity.INFO,
                    "Le chiffre d'affaires baisse à chaque étape."));
        }
        return issues;
    }

    private GroupSummary summarise(List<EntrepreneurResult> results) {
        List<EntrepreneurResult> included = results.stream().filter(EntrepreneurResult::includedInGroup).toList();

        List<String> outliers = results.stream()
                .filter(r -> r.issues().stream().anyMatch(i -> i.type() == IssueType.OUTLIER_JUMP))
                .map(EntrepreneurResult::name)
                .toList();
        List<EntrepreneurResult> withoutOutliers = included.stream().filter(r -> !outliers.contains(r.name())).toList();

        List<BigDecimal> individual = results.stream()
                .filter(r -> r.status() == EvolutionStatus.COMPUTED)
                .map(r -> rawPercentChange(r.start(), r.end()))
                .sorted()
                .toList();

        return new GroupSummary(
                results.size(),
                included.stream().map(EntrepreneurResult::name).toList(),
                sum(included, EntrepreneurResult::start),
                sum(included, EntrepreneurResult::end),
                aggregateEvolution(included),
                outliers,
                aggregateEvolution(withoutOutliers),
                median(individual),
                individual.size());
    }

    private static BigDecimal aggregateEvolution(List<EntrepreneurResult> rows) {
        BigDecimal start = sum(rows, EntrepreneurResult::start);
        return start.signum() > 0 ? percentChange(start, sum(rows, EntrepreneurResult::end)) : null;
    }

    private static BigDecimal percentChange(BigDecimal from, BigDecimal to) {
        return rawPercentChange(from, to).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal rawPercentChange(BigDecimal from, BigDecimal to) {
        return to.subtract(from).multiply(HUNDRED).divide(from, MC);
    }

    private static BigDecimal median(List<BigDecimal> sorted) {
        int n = sorted.size();
        if (n == 0) {
            return null;
        }
        BigDecimal middle = n % 2 == 1
                ? sorted.get(n / 2)
                : sorted.get(n / 2 - 1).add(sorted.get(n / 2)).divide(BigDecimal.valueOf(2), MC);
        return middle.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal sum(List<EntrepreneurResult> rows, Function<EntrepreneurResult, BigDecimal> getter) {
        return rows.stream().map(getter).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String format(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0.##", symbols).format(value);
    }
}
