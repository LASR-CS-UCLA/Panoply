package panoply.apps.smartparty;



public class UserPair implements Comparable<UserPair> {
	String userName1;
	String userName2;
	int userScore;
	
	public UserPair(String user1, String user2, int score) {
	 userScore = score;
	 if(user1.compareTo(user2)<0) { 
		 userName1 = user1; 
		 userName2 = user2; 
		 }
	 else {
		 userName2 = user1;
		 userName1 = user2;
	 }
	}
	
	public void setOverlap(int ol) {
		userScore = ol;
	}

	public boolean equals(Object o) {
		UserPair other = (UserPair) o;
		if(userName1.equals(other.userName1) && userName2.equals(other.userName2)) return true;
		return false;
	}
	
	public int compareTo(UserPair other) {
		if(other==null) return -1;
		if(equals(other)) return 0;
		int u1c = userName1.compareTo(other.userName1);
		if(u1c!=0) return u1c;
		else {
			return userName2.compareTo(other.userName2);
		}
		
		/*
		if(userScore<other.userScore) {
			return -1;
		}
		else if(userScore==other.userScore) {
			return 0;
		}
		else return 1;
		*/
	}

	public String getUserName1() {
		return userName1;
	}

	public String getUserName2() {
		return userName2;
	}

	public int getUserScore() {
		return userScore;
	}
}
