package org.example.util;


import net.jqwik.api.Arbitraries;
import net.jqwik.api.Combinators;
import net.jqwik.api.FixedSeedMode;
import net.jqwik.api.Property;
import org.example.core.InstrumentMapping;
import org.example.core.OrderMatch;
import org.example.core.UserMapping;

import java.util.List;

public class OrderMatchGenerator {
    public static List<String> INSTRUMENTS = List.of("BTCEURP", "ETHEURP", "SOLEURP", "XRPEURP");
    public static List<String> USERS = List.of("S0C00001", "S0C00002", "S0C00003", "S0C00004");
    private static final String FIXED_SEED = "987654";
    private final static UserMapping userMapping = new UserMapping(USERS);
    private final static InstrumentMapping instrumentMapping = new InstrumentMapping(INSTRUMENTS);

    @Property(whenFixedSeed = FixedSeedMode.FAIL, seed = FIXED_SEED)
    public static List<OrderMatch> generateRandomOrderMatches(int count) {

        return Combinators.combine(
                Arbitraries.of(USERS).map(userMapping::getUserIndex),
                Arbitraries.of(INSTRUMENTS).map(instrumentMapping::getInstrumentIndex),
                Arbitraries.of("LONG", "SHRT"),
                Arbitraries.doubles().between(0.00001f, 100.00000f).ofScale(5),
                Arbitraries.doubles().between(0.01f, 1000000.00f).ofScale(2)
        ).as(OrderMatch::new)
                .list().ofSize(count).sample();
    }
}

