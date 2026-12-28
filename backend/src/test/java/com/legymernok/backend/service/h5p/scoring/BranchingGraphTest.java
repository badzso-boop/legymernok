package com.legymernok.backend.service.h5p.scoring;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BranchingGraphTest {

    @Test
    void loopWithExit_canFinishFromEverywhere() {
        BranchingGraph graph = new BranchingGraph(List.of(List.of(1), List.of(0, -1)));
        assertThat(graph.reachable()).containsExactlyInAnyOrder(0, 1);
        assertThat(graph.canFinish()).containsExactlyInAnyOrder(0, 1);
    }

    @Test
    void loopWithoutExit_cannotFinish() {
        BranchingGraph graph = new BranchingGraph(List.of(List.of(1, 3), List.of(2), List.of(1), List.of(-1)));
        assertThat(graph.canFinish()).containsExactlyInAnyOrder(0, 3);
    }

    @Test
    void mergingBranchesAndUnreachableScene() {
        BranchingGraph graph = new BranchingGraph(List.of(List.of(1, 2), List.of(3), List.of(3), List.of(-1), List.of(3)));
        assertThat(graph.reachable()).containsExactlyInAnyOrder(0, 1, 2, 3);
        assertThat(graph.canFinish()).contains(4);
    }
}
