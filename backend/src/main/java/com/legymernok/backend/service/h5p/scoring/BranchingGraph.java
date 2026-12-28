package com.legymernok.backend.service.h5p.scoring;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Egy elágazó történet irányított gráfja. A csúcsok a jelenetek (0..n-1, a történet a 0-ról indul), az élek a
 * továbblépések; a negatív cél befejezés. A nem negatív célok létezését a hívó ellenőrzi.
 */
final class BranchingGraph {

    private final List<List<Integer>> targets;

    /** @param targets jelenetenként a lehetséges továbblépések célja */
    BranchingGraph(List<List<Integer>> targets) {
        this.targets = targets;
    }

    /** A kezdőjelenetből elérhető jelenetek (a kezdőjelenettel együtt). */
    Set<Integer> reachable() {
        return search(0, targets);
    }

    /** Azok a jelenetek, amelyekből vezet út valamelyik befejezéshez. */
    Set<Integer> canFinish() {
        // A befejezésektől visszafelé: a fordított gráfban az n. csúcs a közös „befejezés”.
        int end = targets.size();
        List<List<Integer>> reversed = new ArrayList<>();
        for (int i = 0; i <= end; i++) reversed.add(new ArrayList<>());
        for (int node = 0; node < end; node++) {
            for (int target : targets.get(node)) {
                reversed.get(target < 0 ? end : target).add(node);
            }
        }
        Set<Integer> result = search(end, reversed);
        result.remove(end);
        return result;
    }

    private static Set<Integer> search(int start, List<List<Integer>> edges) {
        Set<Integer> seen = new HashSet<>(Set.of(start));
        Deque<Integer> queue = new ArrayDeque<>(seen);
        while (!queue.isEmpty()) {
            for (int target : edges.get(queue.remove())) {
                if (target >= 0 && seen.add(target)) queue.add(target);
            }
        }
        return seen;
    }
}
