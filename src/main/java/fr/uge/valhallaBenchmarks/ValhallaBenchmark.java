package fr.uge.valhallaBenchmarks;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.Throughput) // ops/sec
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 2, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(value = 1, jvmArgsAppend = {"-Xmx512m", "--enable-preview"})
public class ValhallaBenchmark {

    // This forces the "escape"
    PointClassShort[] classArray_escape;
    PointValueShort[] valueArray_escape;// We'll test iteration speed, so pre-fill the lists
    List<PointClassShort> classList_filled;
    List<PointValueShort> valueList_filled;

    // We need a known size
    static final int LIST_SIZE = 1000;
    
    // We use this to make sure the calculation isn't optimized away
    short[] indexes = new short[1000];
    
    @Setup
    public void setup() {
        // Pre-fill an array to store our "escaping" objects
        classArray_escape = new PointClassShort[indexes.length];
        valueArray_escape = new PointValueShort[indexes.length];
        
        // Fill indexes with random numbers to avoid JIT being too smart
        java.util.Random r = new java.util.Random(123);
        for(short i = 0; i < indexes.length; i++) {
            indexes[i] = (short) r.nextInt(100);
        }

        classList_filled = new ArrayList<>(LIST_SIZE);
        valueList_filled = new ArrayList<>(LIST_SIZE);

        for (int i = 0; i < LIST_SIZE; i++) {
            short value = (short) i;
            classList_filled.add(new PointClassShort(value, value));
            valueList_filled.add(new PointValueShort(value, value));
        }
    }

    // ---
    // BENCHMARK 1: THE "GOOD" CASE (NO ESCAPE)
    // ---

    @Benchmark
    public void testClass_NoEscape(Blackhole bh) {
        long sum = 0;
        for (short i : indexes) {
            // 1. Create object
            PointClassShort p = new PointClassShort(i, i);
            // 2. Use object
            sum += p.getX() + p.getY();
        }
        // 3. "Consume" the result so it's not optimized away
        bh.consume(sum);
    }

    @Benchmark
    public void testValue_NoEscape(Blackhole bh) {
        long sum = 0;
        for (short i : indexes) {
            // 1. Create object
            PointValueShort p = new PointValueShort(i, i);
            // 2. Use object
            sum += p.x() + p.y();
        }
        // 3. "Consume" the result
        bh.consume(sum);
    }

    // ---
    // BENCHMARK 2: THE "BAD" CASE (ESCAPE)
    // ---

    @Benchmark
    public void testClass_Escape(Blackhole bh) {
        for (short i = 0; i < indexes.length; i++) {
            short value = indexes[i];
            // 1. Create object
            PointClassShort p = new PointClassShort(value, value);
            // 2. Force object to "escape" to the heap
            classArray_escape[i] = p;
        }
        bh.consume(classArray_escape);
    }

    @Benchmark
    public void testValue_Escape(Blackhole bh) {
        for (short i = 0; i < indexes.length; i++) {
            short value = (short) indexes[i];
            // 1. Create object
            PointValueShort p = new PointValueShort(value, value);
            // 2. Force object to "escape" to the heap
            valueArray_escape[i] = p;
        }
        bh.consume(valueArray_escape);
    }

    // --- BENCHMARK 4a: Allocation on ADD ---
    @Benchmark
    public void testGeneric_Add_Class(Blackhole bh) {
        List<PointClassShort> list = new ArrayList<>(indexes.length);
        for (int i : indexes) {
            // This MUST allocate a new PointClassShort
            list.add(new PointClassShort((short)i, (short)i));
        }
        bh.consume(list);
    }

    @Benchmark
    public void testGeneric_Add_Value(Blackhole bh) {
        List<PointValueShort> list = new ArrayList<>(indexes.length);
        for (int i : indexes) {
            // If specialization works, this should NOT allocate
            list.add(new PointValueShort((short)i, (short)i));
        }
        bh.consume(list);
    }

    // --- BENCHMARK 4b: Iteration Speed ---
    @Benchmark
    public void testGeneric_Iterate_Class(Blackhole bh) {
        long sum = 0;
        for (PointClassShort p : classList_filled) {
            sum += p.getX() + p.getY();
        }
        bh.consume(sum);
    }

    @Benchmark
    public void testGeneric_Iterate_Value(Blackhole bh) {
        long sum = 0;
        for (PointValueShort p : valueList_filled) {
            sum += p.x() + p.y();
        }
        bh.consume(sum);
    }
}