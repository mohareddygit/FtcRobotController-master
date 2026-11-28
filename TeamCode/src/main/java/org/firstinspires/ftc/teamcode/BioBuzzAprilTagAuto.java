package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.List;

@Autonomous(name="NachoBuzz AprilTag Auto", group="Autonomous")
public class BioBuzzAprilTagAuto extends LinearOpMode {

    // Hardware Mapping Variables
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;
    private DcMotor intakeMotor = null;
    private DcMotor flywheelMotor = null;
    private Servo spacerServo = null;

    // Vision System Variables
    private AprilTagProcessor aprilTag;
    private VisionPortal visionPortal;

    // Configuration Target (Specify the ID you want to track)
    private static final int TARGET_TAG_ID = 1; 
    // Target distance (in inches) from the tag where the robot should stop and fire
    private static final double DESIRED_DISTANCE_INCHES = 12.0; 

    // Servo Position Constants (Mirrored from TeleOp)
    private static final double SERVO_CLOSED_POS = 0.0;
    private static final double SERVO_OPEN_POS = 0.5;

    // Local Runtime Tracker
    private ElapsedTime runtime = new ElapsedTime();

    @Override
    public void runOpMode() {
        telemetry.addData("Status", "Initializing Vision System...");
        telemetry.update();

        // 1. Initialize the built-in AprilTag Processor
        aprilTag = new AprilTagProcessor.Builder().build();

        // 2. Initialize the VisionPortal using a standard plugged-in Webcam
        visionPortal = new VisionPortal.Builder()
                .setCamera(hardwareMap.get(WebcamName.class, "Webcam 1"))
                .addProcessor(aprilTag)
                .build();

        // 3. Map Drive Components (matching your exact configuration names)
        leftDrive     = hardwareMap.get(DcMotor.class, "left_drive");
        rightDrive    = hardwareMap.get(DcMotor.class, "right_drive");
        intakeMotor   = hardwareMap.get(DcMotor.class, "intake");
        flywheelMotor = hardwareMap.get(DcMotor.class, "launcher");
        spacerServo   = hardwareMap.get(Servo.class, "spacer");

        // 4. Configure Directions and Initial Constraints
        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        intakeMotor.setDirection(DcMotor.Direction.FORWARD);
        flywheelMotor.setDirection(DcMotor.Direction.FORWARD);

        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        spacerServo.setPosition(SERVO_CLOSED_POS);

        telemetry.addData("Status", "Hardware Mapped. Ready to detect tags.");
        telemetry.update();

        waitForStart();

        if (opModeIsActive()) {
            boolean targetFound = false;
            AprilTagDetection desiredTag = null;

            telemetry.addData("Auto Step", "Searching for AprilTag ID: " + TARGET_TAG_ID);
            telemetry.update();

            // Drive forward slowly until the camera registers the desired target tag
            runtime.reset();
            while (opModeIsActive() && !targetFound && runtime.seconds() < 5.0) {
                // Apply a slow crawling power while scanning the field
                leftDrive.setPower(0.2);
                rightDrive.setPower(0.2);

                // Fetch live frames from the vision processor pipeline
                List<AprilTagDetection> currentDetections = aprilTag.getDetections();
                for (AprilTagDetection detection : currentDetections) {
                    if (detection.metadata != null && detection.id == TARGET_TAG_ID) {
                        targetFound = true;
                        desiredTag = detection;
                        break; 
                    }
                }
            }

            // If found, enter a corrective approach phase based on the camera feed coordinates
            if (targetFound && desiredTag != null) {
                runtime.reset();
                // Approach the target until the robot reaches optimal distance range or timer expires
                while (opModeIsActive() && runtime.seconds() < 4.0) {
                    
                    // Re-verify the current distance relative to the target tag
                    double currentRange = getUpdatedRange(TARGET_TAG_ID);
                    
                    if (currentRange == -1) {
                        // Lost sight of the tag temporarily, stop moving to avoid crashing
                        leftDrive.setPower(0);
                        rightDrive.setPower(0);
                        continue;
                    }

                    // Calculate the distance error margin
                    double distanceError = currentRange - DESIRED_DISTANCE_INCHES;

                    if (Math.abs(distanceError) < 1.0) {
                        // Inside the acceptable firing threshold zone
                        break;
                    }

                    // Proportional motor power scaling based on distance error
                    double drivePower = distanceError * 0.05; 
                    drivePower = Math.max(-0.4, Math.min(0.4, drivePower)); // Cap speed at 40% to prevent overshooting

                    leftDrive.setPower(drivePower);
                    rightDrive.setPower(drivePower);

                    telemetry.addData("Vision", "Tracking Tag %d | Range: %.2f in", TARGET_TAG_ID, currentRange);
                    telemetry.update();
                }
            }

            // Full brake immediately before beginning the scoring sequence
            leftDrive.setPower(0);
            rightDrive.setPower(0);

            // --- SCORING SEQUENCE (Mirrors NachoBuzz Timings Precisely) ---
            telemetry.addData("Auto Step", "Spinning up launcher...");
            telemetry.update();
            flywheelMotor.setPower(1.0);
            sleep(400); // 0.4-second mechanical requirement for flywheel spool-up

            telemetry.addData("Auto Step", "Opening Spacer and Launching...");
            telemetry.update();
            spacerServo.setPosition(SERVO_OPEN_POS); // Release the physical barrier
            intakeMotor.setPower(1.0);               // Direct the pollen into the wheels
            sleep(2000);                             // Hold power to guarantee a complete exit

            // System shutdown post-fire
            intakeMotor.setPower(0.0);
            flywheelMotor.setPower(0.0);
            spacerServo.setPosition(SERVO_CLOSED_POS);

            // Turn off vision processing cleanly to preserve processing resources
            visionPortal.close();
            
            telemetry.addData("Status", "Autonomous Sequence Finished.");
            telemetry.update();
        }
    }

    /**
     * Helper method to scan the active camera buffer frames and extract an updated distance
     * measurement for a specific target tag ID. Returns -1 if the tag is not currently visible.
     */
    private double getUpdatedRange(int targetId) {
        List<AprilTagDetection> detections = aprilTag.getDetections();
        for (AprilTagDetection detection : detections) {
            if (detection.id == targetId && detection.ftcPose != null) {
                return detection.ftcPose.range; // Range returns absolute point-to-point distance in inches
            }
        }
        return -1; 
    }
}
