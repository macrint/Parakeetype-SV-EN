import ai.onnxruntime.OrtEnvironment;
import org.junit.runner.JUnitCore;

public class OfflineTests {
    public static void main(String[] args) throws Exception {
        OrtEnvironment.getEnvironment().setTelemetry(false);
        JUnitCore.main("org.schabi.parakeetype.inference.BilingualTest");
    }
}
