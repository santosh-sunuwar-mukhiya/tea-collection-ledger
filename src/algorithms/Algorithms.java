package algorithms;

import model.CollectionRecord;
import model.Farmer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Locale;

public final class Algorithms {
    private Algorithms() { }

    // Scans each farmer once and collects case-insensitive partial name matches.
    public static ArrayList<Farmer> linearSearchFarmersByName(ArrayList<Farmer> farmers, String query) {
        ArrayList<Farmer> matches = new ArrayList<>();
        String normalized = query.toLowerCase(Locale.ROOT);
        for (Farmer farmer : farmers) {
            if (farmer.getFullName().toLowerCase(Locale.ROOT).contains(normalized)) matches.add(farmer);
        }
        return matches;
    }

    // Scans every record and returns records whose ISO date matches exactly.
    public static ArrayList<CollectionRecord> linearSearchRecordsByDate(
            LinkedList<CollectionRecord> records, String date) {
        ArrayList<CollectionRecord> matches = new ArrayList<>();
        for (CollectionRecord record : records) {
            if (record.getDate().equals(date)) matches.add(record);
        }
        return matches;
    }

    // Repeatedly halves the sorted farmer range until the requested ID is found or excluded.
    public static Farmer binarySearchFarmerById(ArrayList<Farmer> sortedFarmers, String farmerId) {
        int low = 0;
        int high = sortedFarmers.size() - 1;
        while (low <= high) {
            int middle = low + (high - low) / 2;
            int comparison = sortedFarmers.get(middle).getFarmerId().compareToIgnoreCase(farmerId);
            if (comparison == 0) return sortedFarmers.get(middle);
            if (comparison < 0) low = middle + 1;
            else high = middle - 1;
        }
        return null;
    }

    // Uses adjacent swaps on a copied list; the comparison key controls the requested ordering.
    public static ArrayList<Farmer> bubbleSortFarmersByName(ArrayList<Farmer> farmers, boolean ascending) {
        ArrayList<Farmer> sorted = new ArrayList<>(farmers);
        for (int end = sorted.size() - 1; end > 0; end--) {
            boolean swapped = false;
            for (int i = 0; i < end; i++) {
                int comparison = sorted.get(i).getFullName().compareToIgnoreCase(sorted.get(i + 1).getFullName());
                if (shouldSwap(comparison, ascending)) {
                    Farmer temporary = sorted.get(i);
                    sorted.set(i, sorted.get(i + 1));
                    sorted.set(i + 1, temporary);
                    swapped = true;
                }
            }
            if (!swapped) break;
        }
        return sorted;
    }

    // Bubble-sorts a copy using quantities from the supplied farmer-ID total map.
    public static ArrayList<Farmer> bubbleSortFarmersByQuantity(
            ArrayList<Farmer> farmers, HashMap<String, Double> totals, boolean ascending) {
        ArrayList<Farmer> sorted = new ArrayList<>(farmers);
        for (int end = sorted.size() - 1; end > 0; end--) {
            boolean swapped = false;
            for (int i = 0; i < end; i++) {
                double left = totals.containsKey(sorted.get(i).getFarmerId())
                        ? totals.get(sorted.get(i).getFarmerId()) : 0.0;
                double right = totals.containsKey(sorted.get(i + 1).getFarmerId())
                        ? totals.get(sorted.get(i + 1).getFarmerId()) : 0.0;
                int comparison = Double.compare(left, right);
                if (shouldSwap(comparison, ascending)) {
                    Farmer temporary = sorted.get(i);
                    sorted.set(i, sorted.get(i + 1));
                    sorted.set(i + 1, temporary);
                    swapped = true;
                }
            }
            if (!swapped) break;
        }
        return sorted;
    }

    // Copies the records, recursively divides them, and merges sorted halves by the chosen field.
    public static ArrayList<CollectionRecord> mergeSortRecords(
            LinkedList<CollectionRecord> records, String field, boolean ascending) {
        ArrayList<CollectionRecord> copy = new ArrayList<>(records);
        return mergeSort(copy, field, ascending);
    }

    private static ArrayList<CollectionRecord> mergeSort(
            ArrayList<CollectionRecord> records, String field, boolean ascending) {
        if (records.size() < 2) return records;
        int middle = records.size() / 2;
        ArrayList<CollectionRecord> left = new ArrayList<>();
        ArrayList<CollectionRecord> right = new ArrayList<>();
        for (int i = 0; i < records.size(); i++) {
            if (i < middle) left.add(records.get(i));
            else right.add(records.get(i));
        }
        left = mergeSort(left, field, ascending);
        right = mergeSort(right, field, ascending);
        return merge(left, right, field, ascending);
    }

    private static ArrayList<CollectionRecord> merge(
            ArrayList<CollectionRecord> left, ArrayList<CollectionRecord> right,
            String field, boolean ascending) {
        ArrayList<CollectionRecord> merged = new ArrayList<>(left.size() + right.size());
        int leftIndex = 0;
        int rightIndex = 0;
        while (leftIndex < left.size() && rightIndex < right.size()) {
            int comparison = compareRecords(left.get(leftIndex), right.get(rightIndex), field);
            if (!shouldSwap(comparison, ascending)) merged.add(left.get(leftIndex++));
            else merged.add(right.get(rightIndex++));
        }
        while (leftIndex < left.size()) merged.add(left.get(leftIndex++));
        while (rightIndex < right.size()) merged.add(right.get(rightIndex++));
        return merged;
    }

    private static int compareRecords(CollectionRecord left, CollectionRecord right, String field) {
        if ("weight".equalsIgnoreCase(field)) return Double.compare(left.getWeightKg(), right.getWeightKg());
        if ("amount".equalsIgnoreCase(field)) return Double.compare(left.getAmount(), right.getAmount());
        return left.getDate().compareTo(right.getDate());
    }

    private static boolean shouldSwap(int comparison, boolean ascending) {
        return ascending ? comparison > 0 : comparison < 0;
    }
}
