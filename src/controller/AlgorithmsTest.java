package controller;

import model.CollectionRecord;
import model.Farmer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;

public final class AlgorithmsTest {
    private AlgorithmsTest() { }

    public static void main(String[] args) {
        ArrayList<Farmer> farmers = new ArrayList<>();
        farmers.add(new Farmer("F001", "Sita Rai", "9812345601", "Ilam", "2026-01-01"));
        farmers.add(new Farmer("F002", "Bikash Limbu", "9812345602", "Soktim", "2026-01-01"));
        check(Algorithms.linearSearchFarmersByName(farmers, "sita").size() == 1, "linear name search");
        check(Algorithms.binarySearchFarmerById(farmers, "F002") != null, "binary ID search");
        check(Algorithms.bubbleSortFarmersByName(farmers, true).get(0).getFarmerId().equals("F002"),
                "bubble name sort");
        check(Algorithms.bubbleSortFarmersByName(farmers, false).get(0).getFarmerId().equals("F001"),
                "bubble name descending");
        HashMap<String, Double> totals = new HashMap<>();
        totals.put("F001", 12.0);
        totals.put("F002", 4.0);
        check(Algorithms.bubbleSortFarmersByQuantity(farmers, totals, true).get(0).getFarmerId().equals("F002"),
                "bubble quantity sort");
        check(Algorithms.bubbleSortFarmersByQuantity(farmers, totals, false).get(0).getFarmerId().equals("F001"),
                "bubble quantity descending");
        check(farmers.get(0).getFarmerId().equals("F001"), "bubble sort leaves source unchanged");

        LinkedList<CollectionRecord> records = new LinkedList<>();
        records.add(new CollectionRecord("C002", "F001", "Grade A", 5, 75, "2026-02-02", false));
        records.add(new CollectionRecord("C001", "F002", "Premium", 8, 90, "2026-02-01", true));
        check(Algorithms.linearSearchRecordsByDate(records, "2026-02-01").size() == 1, "linear date search");
        check(Algorithms.mergeSortRecords(records, "date", true).get(0).getRecordId().equals("C001"),
                "merge date sort");
        check(Algorithms.mergeSortRecords(records, "date", false).get(0).getRecordId().equals("C002"),
                "merge date descending");
        check(Algorithms.mergeSortRecords(records, "weight", false).get(0).getRecordId().equals("C001"),
                "merge weight sort");
        check(Algorithms.mergeSortRecords(records, "amount", true).get(0).getRecordId().equals("C002"),
                "merge amount sort");
        check(Algorithms.mergeSortRecords(records, "amount", false).get(0).getRecordId().equals("C001"),
                "merge amount descending");
        check(records.getFirst().getRecordId().equals("C002"), "sort leaves source unchanged");
        System.out.println("Algorithm checks passed.");
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new IllegalStateException("Failed: " + name);
    }
}
