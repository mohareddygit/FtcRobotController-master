package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;

@TeleOp(name = "Webcam Stream Only", group = "Concept")
public class WebcamStreamOpMode extends LinearOpMode {

    private VisionPortal visionPortal;

    @Override
    public void runOpMode() {
        // 1. Link your camera from the hardware map configuration.
        // Make sure your camera is named "Webcam 1" in your configuration profile.
        WebcamName webcamName = hardwareMap.get(WebcamName.class, "Webcam 1");

        // 2. Initialize the Vision Portal.
        // This instantly opens up the stream connection for your Driver Hub.
        visionPortal = new VisionPortal.Builder()
                .setCamera(webcamName)
                .build();

        // 3. Status updates during the INIT phase
        while (opModeInInit()) {
            telemetry.addData("Status", "Camera Initialized");
            telemetry.addData("Tip", "Press the 3 dots (top right) on the Driver Hub and select 'Camera Stream'");
            telemetry.update();
        }

        waitForStart();

        // 4. Keeps running during active match play
        while (opModeIsActive()) {
            telemetry.addData("Status", "OpMode Active");
            telemetry.update();
        }

        // 5. Clean up and close the camera pipeline when stopped
        visionPortal.close();
    }
}
