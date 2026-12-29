import java.util.*;

/**
 * DriveDiet: Java Implementation — Discovery, Cleanup & Pruning
 * KLH University | Dept. of FED | DSA-1 (26SC1203E)
 * Project #22 (Batch No. 22, Section 7)
 * Author: Santosh Boddu (2620030436)
 */
public class SantoshModule {

    // In-Memory Directory Tree Node (Slide 5)
    static class Node {
        String name;
        String path;
        boolean isDir;
        long sizeMB;
        String contentHash;
        List<Node> children;

        // Constructor for Directory
        Node(String name, String path) {
            this.name = name;
            this.path = path;
            this.isDir = true;
            this.children = new ArrayList<>();
        }

        // Constructor for File
        Node(String name, String path, long sizeMB, String contentHash) {
            this.name = name;
            this.path = path;
            this.isDir = false;
            this.sizeMB = sizeMB;
            this.contentHash = contentHash;
        }
    }

    static long totalScannedMB = 0;
    static long reclaimedSpaceMB = 0;
    static Set<String> seenHashes = new HashSet<>(); // Key: "size_hash"
    static List<Node> cleanFiles = new ArrayList<>();

    // Precompute LPS Prefix Array in O(K) time
    static int[] buildLPS(String pattern) {
        int k = pattern.length();
        int[] lps = new int[k];
        int len = 0, i = 1;
        while (i < k) {
            if (pattern.charAt(i) == pattern.charAt(len)) {
                lps[i++] = ++len;
            } else if (len != 0) {
                len = lps[len - 1];
            } else {
                lps[i++] = 0;
            }
        }
        return lps;
    }

    // Linear Pattern Scan in O(M + K) without backtracking
    static boolean kmpSearch(String text, String pattern) {
        text = text.toLowerCase();
        pattern = pattern.toLowerCase();
        int[] lps = buildLPS(pattern);
        int i = 0, j = 0;

        while (i < text.length()) {
            if (text.charAt(i) == pattern.charAt(j)) {
                i++;
                j++;
                if (j == pattern.length()) return true;
            } else if (j != 0) {
                j = lps[j - 1];
            } else {
                i++;
            }
        }
        return false;
    }

    // Check filename against all junk patterns using KMP
    static boolean isJunkFile(String fileName, String[] junkPatterns) {
        for (String pattern : junkPatterns) {
            if (kmpSearch(fileName, pattern)) {
                return true;
            }
        }
        return false;
    }

    // Pre-Order DFS, Hashing Deduplication & Post-Order Pruning
    static void scanAndCleanDFS(Node current, String[] junkPatterns) {
        if (current == null) return;

        if (!current.isDir) {
            totalScannedMB += current.sizeMB;

            // 1. KMP Junk Check
            if (isJunkFile(current.name, junkPatterns)) {
                reclaimedSpaceMB += current.sizeMB;
                System.out.println("[JUNK REMOVED - KMP] " + current.path + " (" + current.sizeMB + " MB)");
                return;
            }

            // 2. Composite Hashing Duplicate Check
            String compositeKey = current.sizeMB + "_" + current.contentHash;
            if (seenHashes.contains(compositeKey)) {
                reclaimedSpaceMB += current.sizeMB;
                System.out.println("[DUPLICATE REMOVED] " + current.path + " (" + current.sizeMB + " MB)");
                return;
            }

            seenHashes.add(compositeKey);
            cleanFiles.add(current);
            System.out.println("[KEPT - CANONICAL] " + current.path + " (" + current.sizeMB + " MB)");
            return;
        }

        // Pre-Order Traversal across children
        Iterator<Node> it = current.children.iterator();
        while (it.hasNext()) {
            Node child = it.next();
            scanAndCleanDFS(child, junkPatterns);
            if (!child.isDir && !cleanFiles.contains(child)) {
                it.remove();
            } else if (child.isDir && child.children.isEmpty()) {
                it.remove();
            }
        }

        // Post-Order DFS: Prune empty folder on return
        if (current.children.isEmpty() && !current.path.equals("/")) {
            System.out.println("[EMPTY FOLDER PRUNED] " + current.path);
        }
    }

    // Driver Code & Slide 9 Concrete Dry Run Verification
    public static void main(String[] args) {
        Node root = new Node("root", "/");

        Node docs = new Node("docs", "/docs");
        docs.children.add(new Node("report.pdf", "/docs/report.pdf", 100, "H1"));

        Node backup = new Node("backup", "/backup");
        backup.children.add(new Node("report_copy.pdf", "/backup/report_copy.pdf", 100, "H1"));

        Node logs = new Node("logs", "/logs");
        logs.children.add(new Node("debug_temp.log", "/logs/debug_temp.log", 50, "H_JUNK"));

        Node archive = new Node("archive", "/archive");
        archive.children.add(new Node("old", "/archive/old")); // Empty folder

        Node media = new Node("media", "/media");
        media.children.add(new Node("video.mp4", "/media/video.mp4", 200, "H2"));

        Node notes = new Node("notes", "/notes");
        notes.children.add(new Node("todo.txt", "/notes/todo.txt", 100, "H3"));

        root.children.addAll(Arrays.asList(docs, backup, logs, archive, media, notes));

        String[] junkPatterns = {".tmp", "~temp", ".cache", "temp"};
        scanAndCleanDFS(root, junkPatterns);

        long cleanTotalMB = totalScannedMB - reclaimedSpaceMB;
        double reclaimedPercent = totalScannedMB > 0 ? (reclaimedSpaceMB * 100.0) / totalScannedMB : 0.0;

        System.out.println();
        System.out.printf("Total Reclaimed Storage: %d MB (%.1f%%)%n", reclaimedSpaceMB, reclaimedPercent);
        System.out.printf("Clean Files Ready for Sync Stage: %d (%d MB)%n", cleanFiles.size(), cleanTotalMB);
    }
}
