Make postgres table and setup connection
compile list of products
add list of products to db
find a way to generate images for each product
add images in bucket, reference in product table
implement public api's 
get random 8-10 api fetch randomness idea:
[
    Set<Long> randomIds = new HashSet<>(); while (randomIds.size() < 10) { long id = random(minId, maxId); if (!excludeSet.contains(id)) { randomIds.add(id); } }
]
add search api

add error handling
add logging
add health checks, metrics
add max-pool-size to db connections
add cors
add rate limiting
cache & backup db later