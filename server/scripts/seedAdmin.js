import "dotenv/config";
import bcrypt from "bcryptjs";
import mongoose from "mongoose";
import connectDB from "../config/db.js";
import User from "../models/User.js";

const seedAdmin = async () => {
  const adminEmail = process.env.ADMIN_EMAIL?.trim().toLowerCase();
  const adminPassword = process.env.ADMIN_PASSWORD;
  const adminName = process.env.ADMIN_NAME?.trim() || "FinSage Admin";

  if (!adminEmail || !adminPassword) {
    console.error(
      "Missing required environment variables: ADMIN_EMAIL and ADMIN_PASSWORD must be set in server/.env"
    );
    process.exit(1);
  }

  const conn = await connectDB();
  if (!conn) {
    console.error("Cannot seed admin account without a valid MongoDB connection.");
    process.exit(1);
  }

  try {
    const existingAdmin = await User.findOne({ email: adminEmail });

    if (existingAdmin) {
      const passwordMatches = await bcrypt.compare(adminPassword, existingAdmin.password);
      if (passwordMatches) {
        console.log(`Admin account already exists and is up to date: ${adminEmail}`);
      } else {
        const salt = await bcrypt.genSalt(10);
        existingAdmin.password = await bcrypt.hash(adminPassword, salt);
        await existingAdmin.save();
        console.log(`Admin account already existed; password hash updated for: ${adminEmail}`);
      }
    } else {
      const salt = await bcrypt.genSalt(10);
      const hashedPassword = await bcrypt.hash(adminPassword, salt);

      await User.create({
        name: adminName,
        email: adminEmail,
        password: hashedPassword,
        currency: "INR",
      });
      console.log(`Admin account created successfully: ${adminEmail}`);
    }
  } catch (error) {
    console.error("Failed to seed admin account:", error.message);
    process.exitCode = 1;
  } finally {
    await mongoose.connection.close();
  }
};

seedAdmin();
