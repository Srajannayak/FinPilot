import mongoose from "mongoose";
import dotenv from "dotenv";

dotenv.config();

const PLACEHOLDER_TOKENS = [
  "<PASSWORD>",
  "<YOUR_PASSWORD>",
  "<db_password>",
  "<password>",
  "your_mongodb_connection_string_here",
];

const connectDB = async () => {
  const uri = process.env.MONGO_URI?.trim();

  if (
    !uri ||
    (!uri.startsWith("mongodb://") && !uri.startsWith("mongodb+srv://")) ||
    PLACEHOLDER_TOKENS.some((token) => uri.includes(token))
  ) {
    console.warn(
      "MongoDB warning: MONGO_URI is missing, malformed, or still contains a password placeholder in server/.env."
    );
    console.warn(
      "Replace <db_password> locally with your URL-encoded MongoDB Atlas database user password."
    );
    return null;
  }

  try {
    const conn = await mongoose.connect(uri);
    console.log(`MongoDB Connected successfully: ${conn.connection.host}/${conn.connection.name}`);
    return conn;
  } catch (error) {
    console.error(`MongoDB connection failed: ${error.message}`);
    console.error(
      "Check that your password is URL-encoded, your IP is allowlisted in MongoDB Atlas Network Access, and MONGO_URI in server/.env is valid."
    );
    return null;
  }
};

export default connectDB;
