package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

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

@Autonomous(name="NachoBuzz: Auto-Pivot Vision Auto", group="Autonomous")
public class BioBuzzSpacerBotAutoPivotVision extends LinearOpMode {

    // Drivetrain Motors
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;
    
    // Intake & Launcher Mechanisms
    private DcMotor intakeMotor = null;
    private DcMotor flywheelMotor = null;
    
    // Custom Gating / Transport Spacer Servo
    private Servo spacerServo = null;

    // Vision System Variables
    private AprilTagProcessor aprilTag;
    private VisionPortal visionPortal;
    
    // Vision & Mechanical Target Constraints
    private static final int TARGET_TAG_ID = 1;          // Target tag element ID
    private static final double DESIRED_DISTANCE = 12.0;  // Stopping distance from tag (inches)

    // Servo Position Constants (Mirrored from TeleOp)
    private static final double SERVO_CLOSED_POS = 0.0; 
    private static final double SERVO_OPEN_POS = 0.5;   

    private ElapsedTime runtime = new ElapsedTime();

    @Override
    public void runOpMode() {
        telemetry.addData("Status", "Initializing Vision Pipeline with Pivot Features...");
        telemetry.update();

        // 1. Initialize the AprilTag Processor
        aprilTag = new AprilTagProcessor.Builder().build();

        // 2. Build the VisionPortal stream mapping "Webcam 1"
        visionPortal = new VisionPortal.Builder()
                .setCamera(hardwareMap.get(WebcamName.class, "Webcam 1"))
                .addProcessor(aprilTag)
                .build();
        
        // 3. Hardware Map matching TeleOp precisely
        leftDrive     = hardwareMap.get(DcMotor.class, "left_drive");
        rightDrive    = hardwareMap.get(DcMotor.class, "right_drive");
        intakeMotor   = hardwareMap.get(DcMotor.class, "intake");
        flywheelMotor = hardwareMap.get(DcMotor.class, "launcher");
        spacerServo   = hardwareMap.get(Servo.class, "spacer");

        // 4. Configure Directions
        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        intakeMotor.setDirection(DcMotor.Direction.FORWARD);
        flywheelMotor.setDirection(DcMotor.Direction.FORWARD);

        // 5. Set Brake Behaviors
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        
        // 6. Initial Position Setup
        spacerServo.setPosition(SERVO_CLOSED_POS);

        telemetry.addData("Status", "Initialization Complete. Ready.");
        telemetry.update();

        // Wait for the game to start (driver presses PLAY)
        waitForStart();

        if (opModeIsActive()) {
            
            // --- STEP 1: Fast time-based push to get close to the target zone ---
            telemetry.addData("Auto Step", "[1/5] Driving Forward (Time-Based)...");
            telemetry.update();
            leftDrive.setPower(0.5);
            rightDrive.setPower(0.5);
            sleep(1000); // Drive for 1.0 second 

            // --- STEP 2: Dual Vision Tracking (Distance & Lateral Alignment) ---
            telemetry.addData("Auto Step", "[2/5] Squaring Up with AprilTag ID: " + TARGET_TAG_ID);
            telemetry.update();
            
            runtime.reset();
            // Spend up to 4.5 seconds correcting position and heading angle
            while (opModeIsActive() && runtime.seconds() < 4.5) {
                
                AprilTagDetection detection = getTargetDetection(TARGET_TAG_ID);

                if (detection == null || detection.ftcPose == null) {
                    // Tag not in view: hold chassis steady to avoid spinning or driving blindly
                    leftDrive.setPower(0);
                    rightDrive.setPower(0);
                    continue;
                }

                // 1. Calculate Error Margins
                double currentRange = detection.ftcPose.range;     // Distance in inches
                double currentBearing = detection.ftcPose.bearing; // Angular error in degrees (- is left, + is right)

                double distanceError = currentRange - DESIRED_DISTANCE;
                double bearingError = currentBearing; 

                // 2. Deadband Check: Stop adjusting if we are perfectly squared and spaced
                if (Math.abs(distanceError) < 0.75 && Math.abs(bearingError) < 1.5) {
                    break;
                }

                // 3. Proportional Control Power Assignments
                double drivePower = distanceError * 0.04; // Linear speed adjustment
                double turnPower  = bearingError * 0.025;  // Rotational speed adjustment

                // 4. Combine vectors using basic Arcade-drive style mixing
                double leftPower  = drivePower + turnPower;
                double rightPower = drivePower - turnPower;

                // 5. Enforce safety clipping limits to avoid aggressive twitching/spinning
                double maxCap = 0.35;
                leftPower  = Math.max(-maxCap, Math.min(maxCap, leftPower));
                rightPower = Math.max(-maxCap, Math.min(maxCap, rightPower));

                leftDrive.setPower(leftPower);
                rightDrive.setPower(rightPower);

                telemetry.addData("Vision Track", "Dist Error: %.1fin | Angle Error: %.1f°", distanceError, bearingError);
                telemetry.addData("Motor Outputs", "L Power: %.2f | R Power: %.2f", leftPower, rightPower);
                telemetry.update();
            }

            // --- STEP 3: Complete Drivetrain Stall ---
            telemetry.addData("Auto Step", "[3/5] Drivetrain Stopped & Locked.");
            telemetry.update();
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            sleep(300); // Pause to let structural inertia settle

            // --- STEP 4: Launcher Pre-Spool Sequence ---
            telemetry.addData("Auto Step", "[4/5] Spinning up launcher...");
            telemetry.update();
            flywheelMotor.setPower(1.0);
            sleep(400); // Exact 0.4-second spool requirement from TeleOp

            // --- STEP 5: Multi-Fire Servo Gate Loop (6 Firing Waves total) ---
            intakeMotor.setPower(1.0); // Keep intake spinning to feed objects cleanly

            for (int i = 0; i <= 5; i++) {
                if (!opModeIsActive()) break;

                telemetry.addData("Auto Step", "[5/5] Firing Wave %d/6", (i + 1));
                telemetry.update();

                // Open the channel
                spacerServo.setPosition(SERVO_OPEN_POS);
                sleep(300); 

                // Block and let launcher build RPM momentum back up
                spacerServo.setPosition(SERVO_CLOSED_POS);
                sleep(400); 
            }

            // Clean system structural shutdown
            intakeMotor.setPower(0.0);
            flywheelMotor.setPower(0.0);
            spacerServo.setPosition(SERVO_CLOSED_POS);
            
            // Close camera processing stream cleanly to save CPU capacity
            visionPortal.close();

            telemetry.addData("Status", "Autonomous Alignment Complete.");
            telemetry.update();
        }
    }

    /**
     * Searches active vision buffers to find and isolate the full detection object data for a specific Target ID.
     * Returns null if the target tag is missing from the camera's frame of reference.
     */
    private AprilTagDetection getTargetDetection(int targetId) {
        List<AprilTagDetection> detections = aprilTag.getDetections();
        for (AprilTagDetection detection : detections) {
            if (detection.id == targetId) {
                return detection; 
            }
        }
        return null; 
    }
}
