package fr.cantale.plugin.leaderboard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KingdomRankingVoteCapTest {

    @Test
    void votesAreCappedAtFivePercent() {
        assertEquals(105.0, KingdomRankingManager.applyVoteCap(100, 20), 0.001);
        assertEquals(103.0, KingdomRankingManager.applyVoteCap(100, 3), 0.001);
        assertEquals(4.0, KingdomRankingManager.applyVoteCap(0, 4), 0.001);
    }
}
