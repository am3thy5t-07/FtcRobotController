
package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.VoltageSensor;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Locale;

@TeleOp(name = "Shooter SysId", group = "Testing")
public class ShooterSysId extends LinearOpMode {

    private DcMotorEx shooter;
    private VoltageSensor battery;

    // Characterization settings
    private static final double MAX_VOLTS = 6.0;
    private static final double RAMP_RATE = 0.25; // Volts per second

    private static final double RAMP_DURATION =
            MAX_VOLTS / RAMP_RATE;

    private static final double DYNAMIC_DURATION = 5.0;

    private static final double SAMPLE_INTERVAL = 0.02;

    private BufferedWriter writer;

    private long startTime;

    @Override
    public void runOpMode() throws InterruptedException {

        shooter = hardwareMap.get(DcMotorEx.class, "shooter");

        battery = hardwareMap.voltageSensor.iterator().next();

        shooter.setMode(
                com.qualcomm.robotcore.hardware.DcMotor.RunMode.RUN_WITHOUT_ENCODER
        );

        shooter.setZeroPowerBehavior(
                com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.FLOAT
        );

        shooter.setPower(0);

        File directory = new File(AppUtil.ROBOT_DATA_DIR, "ShooterSysId");
        directory.mkdirs();

        String filename = "shooter_sysid.csv";

        File outputFile = new File(directory, filename);

        try {
            writer = new BufferedWriter(
                    new FileWriter(outputFile)
            );

            writer.write(
                    "test,time_seconds,battery_voltage," +
                            "commanded_voltage,motor_power,velocity_ticks_per_second"
            );

            writer.newLine();
            writer.flush();

        } catch (IOException e) {
            telemetry.addData("File error", e.getMessage());
            telemetry.update();
            return;
        }

        telemetry.addLine("SHOOTER SYSID");
        telemetry.addLine("Remove all balls before testing.");
        telemetry.addData("Maximum voltage", MAX_VOLTS);
        telemetry.addData("Ramp rate", RAMP_RATE);
        telemetry.addData("Output file", outputFile.getAbsolutePath());
        telemetry.addLine("Press START to begin.");
        telemetry.update();

        waitForStart();

        if (isStopRequested()) {
            closeFile();
            return;
        }

        try {

            // TEST 1: QUASISTATIC FORWARD
            telemetry.addLine("Running quasistatic test...");
            telemetry.update();

            startTime = System.nanoTime();

            while (opModeIsActive()) {

                double elapsed = elapsedTime();

                if (elapsed >= RAMP_DURATION) {
                    break;
                }

                double volts = Math.min(
                        MAX_VOLTS,
                        RAMP_RATE * elapsed
                );

                applyVoltage(volts);

                logData("quasistatic", elapsed, volts);

                displayData("QUASISTATIC", elapsed, volts);

                sleep((long) (SAMPLE_INTERVAL * 1000));
            }

            shooter.setPower(0);

            sleep(2000);

            if (!opModeIsActive()) return;

            // TEST 2: DYNAMIC FORWARD
            telemetry.addLine("Running dynamic test...");
            telemetry.update();

            startTime = System.nanoTime();

            while (opModeIsActive()) {

                double elapsed = elapsedTime();

                if (elapsed >= DYNAMIC_DURATION) {
                    break;
                }

                applyVoltage(MAX_VOLTS);

                logData("dynamic", elapsed, MAX_VOLTS);

                displayData("DYNAMIC", elapsed, MAX_VOLTS);

                sleep((long) (SAMPLE_INTERVAL * 1000));
            }

            telemetry.addLine("Characterization complete!");
            telemetry.update();

        } finally {

            shooter.setPower(0);
            closeFile();

        }
    }

    private void applyVoltage(double volts) {

        double batteryVoltage = battery.getVoltage();

        if (batteryVoltage <= 0) {
            shooter.setPower(0);
            return;
        }

        double power = volts / batteryVoltage;

        power = Math.max(0, Math.min(1, power));

        shooter.setPower(power);
    }

    private void logData(
            String test,
            double time,
            double commandedVolts
    ) {

        double batteryVoltage = battery.getVoltage();
        double motorPower = shooter.getPower();
        double velocity = shooter.getVelocity();

        try {

            writer.write(String.format(
                    Locale.US,
                    "%s,%.4f,%.4f,%.4f,%.4f,%.4f",
                    test,
                    time,
                    batteryVoltage,
                    commandedVolts,
                    motorPower,
                    velocity
            ));

            writer.newLine();
            writer.flush();

        } catch (IOException e) {

            telemetry.addData("Logging error", e.getMessage());

        }
    }

    private void displayData(
            String test,
            double time,
            double volts
    ) {

        telemetry.addData("Test", test);
        telemetry.addData("Time", "%.2f s", time);
        telemetry.addData("Commanded voltage", "%.2f V", volts);
        telemetry.addData("Battery", "%.2f V", battery.getVoltage());
        telemetry.addData("Motor power", "%.3f", shooter.getPower());
        telemetry.addData(
                "Encoder velocity",
                "%.2f ticks/sec",
                shooter.getVelocity()
        );

        telemetry.update();
    }

    private double elapsedTime() {

        return (System.nanoTime() - startTime) / 1e9;
    }

    private void closeFile() {

        if (writer != null) {

            try {
                writer.close();
            } catch (IOException ignored) {
            }

        }
    }
}
