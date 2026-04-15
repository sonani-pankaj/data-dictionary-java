package com.datadictionary.service;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class ClassifierService {

    public record ClassificationResult(boolean detected, String type, String category,
                                       String confidence, String pattern) {
        public static ClassificationResult none() {
            return new ClassificationResult(false, null, null, null, null);
        }
    }

    public record Rule(Pattern pattern, String category, String type, String confidence) {}

    private static final List<Rule> RULES = List.of(
        // ---- PCI: Card Data ----
        rule("\\bcredit[_]?card\\b",         "PCI-CardData",  "PCI", "high"),
        rule("\\bcard[_]?number\\b",          "PCI-CardData",  "PCI", "high"),
        rule("\\bcc[_]?num(ber)?\\b",         "PCI-CardData",  "PCI", "high"),
        rule("\\bdebit[_]?card\\b",           "PCI-CardData",  "PCI", "high"),
        rule("\\b(primary[_]?)?pan\\b",       "PCI-CardData",  "PCI", "medium"),

        // ---- PCI: Security Codes ----
        rule("\\bcvv\\d?\\b",                 "PCI-Security",  "PCI", "high"),
        rule("\\bcvc\\d?\\b",                 "PCI-Security",  "PCI", "high"),
        rule("\\bcsv\\b",                     "PCI-Security",  "PCI", "low"),
        rule("\\bsecurity[_]?code\\b",        "PCI-Security",  "PCI", "high"),
        rule("\\bcard[_]?verification\\b",    "PCI-Security",  "PCI", "high"),
        rule("\\bpin\\b",                     "PCI-Security",  "PCI", "medium"),

        // ---- PCI: Expiry ----
        rule("\\bexp(iry|iration)[_]?date?\\b", "PCI-Expiry", "PCI", "high"),
        rule("\\bcard[_]?exp\\b",             "PCI-Expiry",    "PCI", "high"),
        rule("\\bvalid[_]?thru\\b",           "PCI-Expiry",    "PCI", "high"),

        // ---- PCI: Account ----
        rule("\\baccount[_]?num(ber)?\\b",    "PCI-Account",   "PCI", "high"),
        rule("\\biban\\b",                    "PCI-Account",   "PCI", "high"),
        rule("\\bswift\\b",                   "PCI-Account",   "PCI", "medium"),
        rule("\\bbic\\b",                     "PCI-Account",   "PCI", "medium"),
        rule("\\bsort[_]?code\\b",            "PCI-Account",   "PCI", "high"),
        rule("\\brouting[_]?num(ber)?\\b",    "PCI-Account",   "PCI", "high"),

        // ---- PII: Identity ----
        rule("\\bssn\\b",                     "PII-Identity",  "PII", "high"),
        rule("\\bsocial[_]?security\\b",      "PII-Identity",  "PII", "high"),
        rule("\\bnational[_]?id\\b",          "PII-Identity",  "PII", "high"),
        rule("\\bpassport\\b",               "PII-Identity",  "PII", "high"),
        rule("\\bdriver[_]?licen[sc]e\\b",    "PII-Identity",  "PII", "high"),
        rule("\\blicen[sc]e[_]?num(ber)?\\b", "PII-Identity",  "PII", "medium"),
        rule("\\btax[_]?id\\b",              "PII-Identity",  "PII", "high"),
        rule("\\btin\\b",                    "PII-Identity",  "PII", "medium"),

        // ---- PII: Name ----
        rule("\\bfirst[_]?name\\b",           "PII-Name",     "PII", "high"),
        rule("\\blast[_]?name\\b",            "PII-Name",     "PII", "high"),
        rule("\\bfull[_]?name\\b",            "PII-Name",     "PII", "high"),
        rule("\\bmiddle[_]?name\\b",          "PII-Name",     "PII", "high"),
        rule("\\bmaiden[_]?name\\b",          "PII-Name",     "PII", "high"),
        rule("\\bsurname\\b",                "PII-Name",     "PII", "high"),
        rule("\\bgiven[_]?name\\b",           "PII-Name",     "PII", "high"),

        // ---- PII: Contact ----
        rule("\\bemail\\b",                  "PII-Contact",   "PII", "high"),
        rule("\\bphone\\b",                  "PII-Contact",   "PII", "high"),
        rule("\\bmobile\\b",                 "PII-Contact",   "PII", "high"),
        rule("\\bfax\\b",                    "PII-Contact",   "PII", "medium"),
        rule("\\baddress\\b",               "PII-Contact",   "PII", "medium"),
        rule("\\bstreet\\b",                "PII-Contact",   "PII", "medium"),
        rule("\\bcity\\b",                  "PII-Contact",   "PII", "low"),
        rule("\\bzip[_]?code\\b",            "PII-Contact",   "PII", "medium"),
        rule("\\bpostal[_]?code\\b",          "PII-Contact",   "PII", "medium"),

        // ---- PII: Demographic ----
        rule("\\bdate[_]?of[_]?birth\\b",    "PII-Demographic", "PII", "high"),
        rule("\\bdob\\b",                    "PII-Demographic", "PII", "high"),
        rule("\\bbirth[_]?date\\b",           "PII-Demographic", "PII", "high"),
        rule("\\bgender\\b",                 "PII-Demographic", "PII", "medium"),
        rule("\\bsex\\b",                    "PII-Demographic", "PII", "low"),
        rule("\\bethnicity\\b",              "PII-Demographic", "PII", "high"),
        rule("\\brace\\b",                   "PII-Demographic", "PII", "medium"),
        rule("\\breligion\\b",               "PII-Demographic", "PII", "high"),
        rule("\\bnationality\\b",            "PII-Demographic", "PII", "medium"),

        // ---- PII: Financial ----
        rule("\\bsalary\\b",                 "PII-Financial",  "PII", "high"),
        rule("\\bincome\\b",                 "PII-Financial",  "PII", "high"),
        rule("\\bwage\\b",                   "PII-Financial",  "PII", "high"),
        rule("\\bcompensation\\b",           "PII-Financial",  "PII", "medium"),
        rule("\\bbank[_]?account\\b",         "PII-Financial",  "PII", "high"),

        // ---- PII: Medical ----
        rule("\\bdiagnosis\\b",              "PII-Medical",   "PII", "high"),
        rule("\\bmedical[_]?record\\b",       "PII-Medical",   "PII", "high"),
        rule("\\bpatient[_]?id\\b",           "PII-Medical",   "PII", "high"),
        rule("\\bprescription\\b",           "PII-Medical",   "PII", "high"),
        rule("\\binsurance[_]?id\\b",         "PII-Medical",   "PII", "high"),

        // ---- PII: Digital ----
        rule("\\bip[_]?address\\b",           "PII-Digital",   "PII", "high"),
        rule("\\bmac[_]?address\\b",          "PII-Digital",   "PII", "high"),
        rule("\\bdevice[_]?id\\b",            "PII-Digital",   "PII", "medium"),
        rule("\\busername\\b",               "PII-Digital",   "PII", "medium"),
        rule("\\buser[_]?agent\\b",           "PII-Digital",   "PII", "medium")
    );

    private static Rule rule(String regex, String category, String type, String confidence) {
        return new Rule(Pattern.compile(regex, Pattern.CASE_INSENSITIVE), category, type, confidence);
    }

    public static String normalise(String name) {
        return name.replaceAll("([a-z])([A-Z])", "$1_$2")
                   .toLowerCase()
                   .replaceAll("^_+|_+$", "");
    }

    public ClassificationResult classify(String columnName) {
        String norm = normalise(columnName);
        for (Rule rule : RULES) {
            if (rule.pattern().matcher(norm).find()) {
                return new ClassificationResult(true, rule.type(), rule.category(),
                        rule.confidence(), rule.pattern().pattern());
            }
        }
        return ClassificationResult.none();
    }

    public List<Rule> getRules() {
        return RULES;
    }
}
