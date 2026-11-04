import mongoose from "mongoose";
import dotenv from "dotenv";

dotenv.config();

const connectDB = async () => {
  const uri = process.env.MONGO_URI;

  if (!uri || (!uri.startsWith("mongodb://") && !uri.startsWith("mongodb+srv://")) || uri.includes("<PASSWORD>") || uri.includes("<YOUR_PASSWORD>") || uri.includes("your_mongodb_connection_string_here")) {
    console.warn("MongoDB warning: MONGO_URI is missing, malformed, or still contains a password placeholder in .env.");
    console.warn("Please configure MONGO_URI in server/.env with your valid MongoDB password.");
    return null;
  }

  try {
    const conn = await mongoose.connect(uri);
    console.log(`MongoDB Connected: ${conn.connection.host}`);
    return conn;
  } catch (error) {
    console.error(`MongoDB connection error: ${error.message}`);
    return null;
  }
};

export default connectDB;
