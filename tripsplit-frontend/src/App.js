
import React, { useState, useEffect } from "react";
import "./App.css";

function App() {
  const API = "http://localhost:8080";

  const [page, setPage] = useState("login");

  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");

  const [loggedIn, setLoggedIn] = useState(false);

  const [trips, setTrips] = useState([]);
  const [tripName, setTripName] = useState("");
  const [destination, setDestination] = useState("");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [selectedTrip, setSelectedTrip] = useState(null);
  const [friendEmail, setFriendEmail] = useState("");
  const [members, setMembers] = useState([]);
  const [expenses, setExpenses] = useState([]);
  const [settlementSuggestions, setSettlementSuggestions] = useState([]);
  const [settlements, setSettlements] = useState([]);
  const [settlementPaidBy, setSettlementPaidBy] = useState("");
  const [settlementReceivedBy, setSettlementReceivedBy] = useState("");
  const [settlementAmount, setSettlementAmount] = useState("");
  const [settlementDate, setSettlementDate] = useState("");
  const [expenseDescription, setExpenseDescription] = useState("");
  const [expenseAmount, setExpenseAmount] = useState("");
  const [expenseCategory, setExpenseCategory] = useState("FOOD");
  const [paidByUserId, setPaidByUserId] = useState("");
  const [expenseDate, setExpenseDate] = useState("");
  const [splitType, setSplitType] = useState("EQUAL");
  const [editingExpenseId, setEditingExpenseId] = useState(null);
  const register = async (e) => {
    e.preventDefault();

    try {
      const response = await fetch(`${API}/api/auth/register`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: "include",
        body: JSON.stringify({
          fullName,
          email,
          password
        })
      });

      const result = await response.json();

      if (response.ok && result.success) {
        alert("Registration successful! Please login.");
        setFullName("");
        setEmail("");
        setPassword("");
        setPage("login");
      } else {
        alert(result.message || "Registration failed");
      }
    } catch (error) {
      alert("Backend connection failed!");
    }
  };

  const login = async (e) => {
    e.preventDefault();

    try {
      const response = await fetch(`${API}/api/auth/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: "include",
        body: JSON.stringify({ email, password })
      });

      const result = await response.json();

      if (response.ok && result.success) {
        setLoggedIn(true);
        alert("Login successful!");
      } else {
        alert(result.message || "Login failed");
      }
    } catch (error) {
      alert("Backend connection failed!");
    }
  };

  const fetchTrips = async () => {
    try {
      const response = await fetch(`${API}/api/trips`, {
        credentials: "include"
      });

      if (!response.ok) throw new Error("Unable to fetch trips");

      const result = await response.json();
      setTrips(result.data || []);
    } catch (error) {
      console.log("Error fetching trips:", error);
    }
  };

  useEffect(() => {
    if (loggedIn) fetchTrips();
  }, [loggedIn]);

  const createTrip = async (e) => {
    e.preventDefault();

    const newTrip = {
      tripName,
      destination,
      startDate,
      endDate
    };

    try {
      const response = await fetch(`${API}/api/trips`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: "include",
        body: JSON.stringify(newTrip)
      });

      const result = await response.json();

      if (response.ok) {
        alert("Trip created successfully!");
        setTripName("");
        setDestination("");
        setStartDate("");
        setEndDate("");
        fetchTrips();
      } else {
        alert(result.message || "Trip creation failed");
      }
    } catch (error) {
      alert("Backend connection failed!");
    }
  };

  const fetchMembers = async (tripId) => {
    try {
      const response = await fetch(`${API}/api/trips/${tripId}/members`, {
        credentials: "include"
      });

      const result = await response.json();

      if (response.ok) {
        setMembers(result.data || []);
      } else {
        alert(result.message || "Failed to fetch members");
      }
    } catch (error) {
      alert("Unable to fetch members");
    }
  };
  const fetchExpenses = async (tripId) => {
    try {
      const response = await fetch(
          `${API}/api/trips/${tripId}/expenses`,
          {
            credentials: "include"
          }
      );

      const result = await response.json();

      if (response.ok) {
        setExpenses(result.data || []);
      } else {
        alert(result.message || "Failed to fetch expenses");
      }
    } catch (error) {
      alert("Unable to fetch expenses");
    }
  };
  const fetchSettlementSuggestions = async (tripId) => {
    try {
      const response = await fetch(
          `${API}/api/trips/${tripId}/settlements/suggestions`,
          { credentials: "include" }
      );

      const result = await response.json();

      if (response.ok) {
        setSettlementSuggestions(result.data || []);
      } else {
        alert(result.message || "Failed to fetch settlement suggestions");
      }
    } catch (error) {
      alert("Unable to fetch settlement suggestions");
    }
  };

  const fetchSettlements = async (tripId) => {
    try {
      const response = await fetch(
          `${API}/api/trips/${tripId}/settlements`,
          { credentials: "include" }
      );

      const result = await response.json();

      if (response.ok) {
        setSettlements(result.data || []);
      } else {
        alert(result.message || "Failed to fetch settlements");
      }
    } catch (error) {
      alert("Unable to fetch settlements");
    }
  };
  const recordSettlement = async (e) => {
    e.preventDefault();

    if (settlementPaidBy === settlementReceivedBy) {
      alert("Payer and receiver must be different!");
      return;
    }

    try {
      const response = await fetch(
          `${API}/api/trips/${selectedTrip.id}/settlements`,
          {
            method: "POST",
            headers: {
              "Content-Type": "application/json"
            },
            credentials: "include",
            body: JSON.stringify({
              paidByUserId: Number(settlementPaidBy),
              receivedByUserId: Number(settlementReceivedBy),
              amount: Number(settlementAmount),
              paymentDate: settlementDate || null
            })
          }
      );

      const result = await response.json();

      if (response.ok) {
        alert("Settlement recorded successfully!");

        setSettlementPaidBy("");
        setSettlementReceivedBy("");
        setSettlementAmount("");
        setSettlementDate("");

        fetchSettlements(selectedTrip.id);
        fetchSettlementSuggestions(selectedTrip.id);
      } else {
        alert(result.message || "Failed to record settlement");
      }
    } catch (error) {
      alert("Unable to record settlement");
    }
  };
  const completeSettlement = async (settlementId) => {
    try {
      const response = await fetch(
          `${API}/api/settlements/${settlementId}/complete`,
          {
            method: "PATCH",
            credentials: "include"
          }
      );

      const result = await response.json();

      if (response.ok) {
        alert("Settlement completed successfully!");
        fetchSettlements(selectedTrip.id);
        fetchSettlementSuggestions(selectedTrip.id);
      } else {
        alert(result.message || "Failed to complete settlement");
      }
    } catch (error) {
      alert("Unable to complete settlement");
    }
  };
  const deleteExpense = async (expenseId) => {
    const confirmDelete = window.confirm(
        "Are you sure you want to delete this expense?"
    );

    if (!confirmDelete) return;

    try {
      const response = await fetch(
          `${API}/api/expenses/${expenseId}`,
          {
            method: "DELETE",
            credentials: "include"
          }
      );

      const result = await response.json();

      if (response.ok) {
        alert("Expense deleted successfully!");
        fetchExpenses(selectedTrip.id);
      } else {
        alert(result.message || "Failed to delete expense");
      }
    } catch (error) {
      alert("Unable to delete expense");
    }
  };
  const editExpense = (expense) => {
    setEditingExpenseId(expense.id);
    setExpenseDescription(expense.description);
    setExpenseAmount(expense.amount);
    setExpenseCategory(expense.category);
    setPaidByUserId(String(expense.paidById));
    setExpenseDate(expense.expenseDate);
    setSplitType(expense.splitType);
  };
  const addExpense = async (e) => {
    e.preventDefault();

    const isEditing = editingExpenseId !== null;

    const url = isEditing
        ? `${API}/api/expenses/${editingExpenseId}`
        : `${API}/api/trips/${selectedTrip.id}/expenses`;

    const method = isEditing ? "PUT" : "POST";

    if (!selectedTrip) {
      alert("Please select a trip");
      return;
    }

    const expenseData = {
      description: expenseDescription,
      amount: Number(expenseAmount),
      category: expenseCategory,
      paidByUserId: Number(paidByUserId),
      expenseDate: expenseDate,
      splitType: splitType
    };

    try {
      const response = await fetch(url, {
        method: method,
            headers: {
              "Content-Type": "application/json"
            },
            credentials: "include",
            body: JSON.stringify(expenseData)
          }
      );

      const result = await response.json();

      if (response.ok) {
        alert(isEditing ? "Expense updated successfully!" : "Expense added successfully!");

        setExpenseDescription("");
        setExpenseAmount("");
        setExpenseCategory("FOOD");
        setPaidByUserId("");
        setExpenseDate("");
        setSplitType("EQUAL");
        setEditingExpenseId(null);

        fetchExpenses(selectedTrip.id);
      } else {
        alert(result.message || "Failed to add expense");
      }
    } catch (error) {
      alert("Unable to add expense");
    }
  };


  const addFriend = async (e) => {
    e.preventDefault();

    try {
      const response = await fetch(
          `${API}/api/trips/${selectedTrip.id}/members`,
          {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            credentials: "include",
            body: JSON.stringify({ email: friendEmail })
          }
      );

      const result = await response.json();

      if (response.ok) {
        alert("Friend added successfully!");
        setFriendEmail("");
        fetchMembers(selectedTrip.id);
      } else {
        alert(result.message || "Failed to add friend");
      }
    } catch (error) {
      alert("Unable to add friend");
    }
  };

  const removeFriend = async (userId) => {
    try {
      const response = await fetch(
          `${API}/api/trips/${selectedTrip.id}/members/${userId}`,
          {
            method: "DELETE",
            credentials: "include"
          }
      );

      const result = await response.json();

      if (response.ok) {
        alert("Friend removed successfully!");
        fetchMembers(selectedTrip.id);
      } else {
        alert(result.message || "Failed to remove friend");
      }
    } catch (error) {
      alert("Unable to remove friend");
    }
  };
  return (
      <div className="app">
        {!loggedIn ? (
            <section className="login-page">
              <div className="login-left">
                <div className="brand">✈ TripSplit Friends</div>

                <div className="welcome-text">
                  <span className="tagline">YOUR JOURNEY STARTS HERE</span>
                  <h1>
                    Travel together.
                    <br />
                    <span>Share better.</span>
                  </h1>
                  <p>
                    Plan unforgettable trips with your friends, organize your
                    journeys and make every moment count.
                  </p>
                </div>

                <div className="travel-image">
                  <img
                      src="https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=1000"
                      alt="Beautiful mountains"
                  />
                </div>
              </div>

              <div className="login-right">
                <div className="login-card">
                  <div className="login-icon">✈</div>

                  {page === "login" ? (
                      <>
                        <h2>Welcome back!</h2>
                        <p className="login-subtitle">
                          Sign in to continue your adventure.
                        </p>

                        <form onSubmit={login}>
                          <label>Email Address</label>
                          <input
                              type="email"
                              placeholder="Enter your email"
                              value={email}
                              onChange={(e) => setEmail(e.target.value)}
                              required
                          />

                          <label>Password</label>
                          <input
                              type="password"
                              placeholder="Enter your password"
                              value={password}
                              onChange={(e) => setPassword(e.target.value)}
                              required
                          />

                          <button type="submit">Login to your account →</button>
                        </form>

                        <p className="login-footer">
                          Don't have an account?{" "}
                          <span onClick={() => setPage("register")}>
                      Register here
                    </span>
                        </p>
                      </>
                  ) : (
                      <>
                        <h2>Create Account</h2>
                        <p className="login-subtitle">
                          Join TripSplit Friends and start planning!
                        </p>

                        <form onSubmit={register}>
                          <label>Full Name</label>
                          <input
                              type="text"
                              placeholder="Enter your full name"
                              value={fullName}
                              onChange={(e) => setFullName(e.target.value)}
                              required
                          />

                          <label>Email Address</label>
                          <input
                              type="email"
                              placeholder="Enter your email"
                              value={email}
                              onChange={(e) => setEmail(e.target.value)}
                              required
                          />

                          <label>Password</label>
                          <input
                              type="password"
                              placeholder="Create a password"
                              value={password}
                              onChange={(e) => setPassword(e.target.value)}
                              required
                          />

                          <button type="submit">Create Account →</button>
                        </form>

                        <p className="login-footer">
                          Already have an account?{" "}
                          <span onClick={() => setPage("login")}>
                      Login here
                    </span>
                        </p>
                      </>
                  )}
                </div>
              </div>
            </section>
        ) : (
            <>
              <header>
                <h1>TripSplit Friends</h1>
                <p>Plan trips. Share memories. Stay organized.</p>
              </header>

              <main>
                <section className="form-section">
                  <h2>Create a New Trip</h2>

                  <form onSubmit={createTrip}>
                    <input
                        type="text"
                        placeholder="Trip Name"
                        value={tripName}
                        onChange={(e) => setTripName(e.target.value)}
                        required
                    />

                    <input
                        type="text"
                        placeholder="Destination"
                        value={destination}
                        onChange={(e) => setDestination(e.target.value)}
                        required
                    />

                    <label>Start Date</label>
                    <input
                        type="date"
                        value={startDate}
                        onChange={(e) => setStartDate(e.target.value)}
                        required
                    />

                    <label>End Date</label>
                    <input
                        type="date"
                        value={endDate}
                        onChange={(e) => setEndDate(e.target.value)}
                        required
                    />

                    <button type="submit">Create Trip</button>
                  </form>
                </section>

                <section className="trips-section">
                  <h2>My Trips</h2>

                  {trips.length === 0 ? (
                      <p>No trips found. Create your first trip!</p>
                  ) : (
                      trips.map((trip) => (
                          <div className="trip-card" key={trip.id}>
                            <h3>{trip.tripName}</h3>
                            <p>📍 {trip.destination}</p>
                            <p>Start: {trip.startDate}</p>
                            <p>End: {trip.endDate}</p>

                            <button
                                onClick={() => {
                                  setSelectedTrip(trip);
                                  fetchMembers(trip.id);
                                  fetchExpenses(trip.id);
                                  fetchSettlementSuggestions(trip.id);
                                  fetchSettlements(trip.id);
                                }}
                            >
                              Manage Friends
                            </button>
                          </div>
                      ))
                  )}
                </section>
                {selectedTrip && (

                    <section className="form-section">
                      <h2>Manage Friends - {selectedTrip.tripName}</h2>

                      <form onSubmit={addFriend}>
                        <input
                            type="email"
                            placeholder="Enter friend's registered email"
                            value={friendEmail}
                            onChange={(e) => setFriendEmail(e.target.value)}
                            required
                        />

                        <button type="submit">Add Friend</button>
                      </form>

                      <h3>Trip Members</h3>

                      {members.length === 0 ? (
                          <p>No members found.</p>
                      ) : (
                          members.map((member) => (
                              <div key={member.userId}>
                                <p>{member.fullName} - {member.email}</p>

                                <button
                                    onClick={() => removeFriend(member.userId)}
                                >
                                  Remove
                                </button>
                              </div>
                          ))
                      )}
                      <h3>Add Expense</h3>

                      <form onSubmit={addExpense}>
                        <input
                            type="text"
                            placeholder="Expense description"
                            value={expenseDescription}
                            onChange={(e) => setExpenseDescription(e.target.value)}
                            required
                        />

                        <input
                            type="number"
                            placeholder="Amount"
                            min="0.01"
                            step="0.01"
                            value={expenseAmount}
                            onChange={(e) => setExpenseAmount(e.target.value)}
                            required
                        />

                        <select
                            value={expenseCategory}
                            onChange={(e) => setExpenseCategory(e.target.value)}
                        >
                          {["FOOD", "TRANSPORT", "ACCOMMODATION", "SHOPPING", "ENTERTAINMENT", "FUEL", "TICKETS", "OTHER"].map(category => (
                              <option key={category} value={category}>{category}</option>
                          ))}
                        </select>

                        <select
                            value={paidByUserId}
                            onChange={(e) => setPaidByUserId(e.target.value)}
                            required
                        >
                          <option value="">Select who paid</option>
                          {members.map(member => (
                              <option key={member.userId} value={member.userId}>
                                {member.fullName}
                              </option>
                          ))}
                        </select>

                        <input
                            type="date"
                            value={expenseDate}
                            onChange={(e) => setExpenseDate(e.target.value)}
                            required
                        />

                        <select
                            value={splitType}
                            onChange={(e) => setSplitType(e.target.value)}
                        >
                          <option value="EQUAL">Equal</option>
                          <option value="UNEQUAL">Unequal</option>
                          <option value="PERCENTAGE">Percentage</option>
                        </select>

                        <button type="submit">
                          {editingExpenseId ? "Update Expense" : "Add Expense"}
                        </button>
                      </form>
                      <h3>Expense History</h3>

                      {expenses.length === 0 ? (
                          <p>No expenses added yet.</p>
                      ) : (
                          expenses.map((expense) => (
                              <div key={expense.id} className="expense-card">
                                <h4>{expense.description}</h4>
                                <p>Amount: ₹{expense.amount}</p>
                                <p>Category: {expense.category}</p>
                                <p>Paid by: {expense.paidByName}</p>
                                <p>Date: {expense.expenseDate}</p>
                                <p>Split: {expense.splitType}</p>
                                <button onClick={() => editExpense(expense)}>
                                  Edit
                                </button>
                                <button
                                    onClick={() => deleteExpense(expense.id)}
                                    style={{ backgroundColor: "red", color: "white" }}
                                >
                                  Delete
                                </button>
                              </div>
                          ))
                      )}
                      <h3>Settlement Suggestions</h3>

                      {settlementSuggestions.length === 0 ? (
                          <p>No pending settlements. Everyone is settled!</p>
                      ) : (
                          settlementSuggestions.map((suggestion, index) => (
                              <div key={index} className="expense-card">
                                <p>
                                  <strong>From:</strong> {suggestion.fromUserName}
                                </p>
                                <p>
                                  <strong>To:</strong> {suggestion.toUserName}
                                </p>
                                <p>
                                  <strong>Amount:</strong> ₹{suggestion.amount}
                                </p>
                              </div>
                          ))
                      )}
                      <h3>Record Settlement</h3>

                      <form onSubmit={recordSettlement}>
                        <label>Paid By</label>
                        <select
                            value={settlementPaidBy}
                            onChange={(e) => setSettlementPaidBy(e.target.value)}
                            required
                        >
                          <option value="">Select payer</option>
                          {members.map((member) => (
                              <option key={member.userId} value={member.userId}>
                                {member.fullName}
                              </option>
                          ))}
                        </select>

                        <label>Received By</label>
                        <select
                            value={settlementReceivedBy}
                            onChange={(e) => setSettlementReceivedBy(e.target.value)}
                            required
                        >
                          <option value="">Select receiver</option>
                          {members.map((member) => (
                              <option key={member.userId} value={member.userId}>
                                {member.fullName}
                              </option>
                          ))}
                        </select>

                        <label>Amount</label>
                        <input
                            type="number"
                            min="0.01"
                            step="0.01"
                            placeholder="Enter amount"
                            value={settlementAmount}
                            onChange={(e) => setSettlementAmount(e.target.value)}
                            required
                        />

                        <label>Payment Date</label>
                        <input
                            type="date"
                            value={settlementDate}
                            onChange={(e) => setSettlementDate(e.target.value)}
                        />

                        <button type="submit">Record Settlement</button>
                      </form>
                      <h3>Settlement History</h3>

                      {settlements.length === 0 ? (
                          <p>No settlements recorded yet.</p>
                      ) : (
                          settlements.map((settlement) => (
                              <div key={settlement.id} className="expense-card">
                                <p>
                                  <strong>Paid by:</strong> {settlement.paidByName}
                                </p>
                                <p>
                                  <strong>Received by:</strong> {settlement.receivedByName}
                                </p>
                                <p>
                                  <strong>Amount:</strong> ₹{settlement.amount}
                                </p>
                                <p>
                                  <strong>Status:</strong> {settlement.status}
                                </p>
                                {settlement.status === "PENDING" && (
                                    <button
                                        onClick={() => completeSettlement(settlement.id)}
                                    >
                                      Mark as Completed
                                    </button>
                                )}
                              </div>
                          ))
                      )}
                    </section>
                )}
              </main>
            </>
        )}
      </div>
  );
}

export default App;
